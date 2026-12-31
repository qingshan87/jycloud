package com.jycloud.service.agent.support;

import com.jycloud.service.agent.config.AgentStateProperties;
import io.agentscope.core.state.AgentStateStore;
import io.agentscope.core.state.State;
import io.agentscope.core.state.VersionedState;
import io.agentscope.core.util.JsonUtils;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 基于 Redis Hash 的 AgentScope 状态存储。
 *
 * <p>调用链：AgentRuntimeFactory/AgentChatRuntimeService → 本类 → Redis。
 * 每个 tenantId:userId 下的 sessionId 使用独立 Hash；保存、列表和版本 CAS 都刷新 TTL。</p>
 */
@Component
@RequiredArgsConstructor
public class RedisAgentStateStore implements AgentStateStore {

    private static final String STATE_PREFIX = "s:";
    private static final String VERSION_PREFIX = "v:";
    private static final String LIST_PREFIX = "l:";

    private static final DefaultRedisScript<Long> SAVE_IF_VERSION_SCRIPT =
            new DefaultRedisScript<>("""
                    local current = tonumber(redis.call('HGET', KEYS[1], ARGV[1]))
                    if not current then current = 0 end
                    local expected = tonumber(ARGV[2])
                    if expected ~= -1 and current ~= expected then
                        return -1
                    end
                    local next = current + 1
                    redis.call('HSET', KEYS[1],
                        ARGV[1], next,
                        ARGV[3], ARGV[4])
                    redis.call('EXPIRE', KEYS[1], ARGV[5])
                    return next
                    """, Long.class);

    private final StringRedisTemplate redisTemplate;
    private final AgentStateProperties properties;

    /**
     * 保存单个状态对象；底层使用版本 CAS 写入。
     */
    @Override
    public void save(String userId, String sessionId, String key, State state) {
        long version = saveIfVersion(userId, sessionId, key, state, UNVERSIONED);
        if (version < 0) {
            throw new IllegalStateException("保存Agent状态失败");
        }
    }

    @Override
    public boolean supportsVersioning() {
        return true;
    }

    /**
     * 读取状态对象及其版本，不存在时返回空 Optional。
     */
    @Override
    public <T extends State> VersionedState<T> getVersioned(
            String userId, String sessionId, String key, Class<T> type) {
        String hashKey = sessionKey(userId, sessionId);
        List<Object> values = redisTemplate.opsForHash().multiGet(
                hashKey, List.of(stateField(key), versionField(key)));
        String json = values == null || values.isEmpty() ? null : stringValue(values.get(0));
        String versionValue = values == null || values.size() < 2
                ? null
                : stringValue(values.get(1));
        if (StringUtils.isBlank(json)) {
            return new VersionedState<>(null, 0);
        }
        long version = StringUtils.isBlank(versionValue) ? 0 : Long.parseLong(versionValue);
        T state = JsonUtils.getJsonCodec().fromJson(json, type);
        return new VersionedState<>(state, version);
    }

    /**
     * 使用 Lua 脚本原子校验版本并写入状态，返回新版本；版本冲突返回负值。
     */
    @Override
    public long saveIfVersion(
            String userId, String sessionId, String key, State state, long expectedVersion) {
        String hashKey = sessionKey(userId, sessionId);
        String json = JsonUtils.getJsonCodec().toJson(state);
        Long version = redisTemplate.execute(
                SAVE_IF_VERSION_SCRIPT,
                List.of(hashKey),
                versionField(key),
                String.valueOf(expectedVersion),
                stateField(key),
                json,
                String.valueOf(properties.getTtl().toSeconds()));
        if (version != null && version > 0) {
            touchSessionIndex(userId, sessionId);
        }
        return version == null ? -1 : version;
    }

    @Override
    public void save(String userId, String sessionId, String key, List<? extends State> states) {
        String hashKey = sessionKey(userId, sessionId);
        redisTemplate.opsForHash().put(
                hashKey,
                listField(key),
                JsonUtils.getJsonCodec().toJson(states == null ? List.of() : states));
        redisTemplate.expire(hashKey, properties.getTtl());
        touchSessionIndex(userId, sessionId);
    }

    @Override
    public <T extends State> Optional<T> get(
            String userId, String sessionId, String key, Class<T> type) {
        return Optional.ofNullable(getVersioned(userId, sessionId, key, type).value());
    }

    @Override
    public <T extends State> List<T> getList(
            String userId, String sessionId, String key, Class<T> type) {
        Object value = redisTemplate.opsForHash().get(
                sessionKey(userId, sessionId), listField(key));
        String json = stringValue(value);
        if (StringUtils.isBlank(json)) {
            return List.of();
        }
        Object parsed = JsonUtils.getJsonCodec().fromJson(json, Object.class);
        if (!(parsed instanceof List<?> list)) {
            return List.of();
        }
        List<T> result = new ArrayList<>(list.size());
        for (Object item : list) {
            result.add(JsonUtils.getJsonCodec().convertValue(item, type));
        }
        return result;
    }

    @Override
    public boolean exists(String userId, String sessionId) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(sessionKey(userId, sessionId)));
    }

    /**
     * 删除整个会话状态，用于新一轮消息重建或会话删除。
     */
    @Override
    public void delete(String userId, String sessionId) {
        redisTemplate.delete(sessionKey(userId, sessionId));
        redisTemplate.opsForSet().remove(sessionIndexKey(userId), encode(sessionId));
    }

    @Override
    public void delete(String userId, String sessionId, String key) {
        redisTemplate.opsForHash().delete(
                sessionKey(userId, sessionId),
                stateField(key),
                versionField(key),
                listField(key));
    }

    @Override
    public Set<String> listSessionIds(String userId) {
        Set<String> encoded = redisTemplate.opsForSet().members(sessionIndexKey(userId));
        if (encoded == null || encoded.isEmpty()) {
            return Set.of();
        }
        Set<String> result = new HashSet<>();
        encoded.forEach(value -> {
            String sessionId = decode(value);
            if (exists(userId, sessionId)) {
                result.add(sessionId);
            }
        });
        return result;
    }

    private void touchSessionIndex(String userId, String sessionId) {
        String indexKey = sessionIndexKey(userId);
        redisTemplate.opsForSet().add(indexKey, encode(sessionId));
        redisTemplate.expire(indexKey, properties.getTtl());
    }

    private String sessionKey(String userId, String sessionId) {
        return properties.getKeyPrefix() + ":state:"
                + encode(normalizeUser(userId)) + ":"
                + encode(requireSessionId(sessionId));
    }

    private String sessionIndexKey(String userId) {
        return properties.getKeyPrefix() + ":state:index:" + encode(normalizeUser(userId));
    }

    private static String stateField(String key) {
        return STATE_PREFIX + key;
    }

    private static String versionField(String key) {
        return VERSION_PREFIX + key;
    }

    private static String listField(String key) {
        return LIST_PREFIX + key;
    }

    private static String encode(String value) {
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    private static String decode(String value) {
        return new String(
                Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
    }

    private static String normalizeUser(String userId) {
        return StringUtils.isBlank(userId) ? "__anon__" : userId;
    }

    private static String requireSessionId(String sessionId) {
        if (StringUtils.isBlank(sessionId)) {
            throw new IllegalArgumentException("sessionId不能为空");
        }
        return sessionId;
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
