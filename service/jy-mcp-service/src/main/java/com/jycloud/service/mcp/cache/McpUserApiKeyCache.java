package com.jycloud.service.mcp.cache;

import com.alibaba.fastjson2.JSON;
import com.jycloud.tool.cache.helper.RedisCacheHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * MCP 用户 API Key 校验结果缓存。
 *
 * <p>缓存维度是<b>密钥哈希</b>（{@code SHA-256(完整密钥)}），与认证查询键保持一致：校验入口
 * 拿到客户端提交的密钥后先整体求哈希，再用哈希查本缓存；未命中才回源 {@code t_mcp_user_api_key}
 * （唯一索引 {@code uk_key_hash}，命中即认证通过）并回填缓存。哈希全局唯一，因此缓存键不带租户
 * 维度——认证发生在租户上下文建立之前，此时也取不到 tenantId。</p>
 *
 * <p>缓存内容按开发文档 4.1 节约定：{@code apiKeyId} / {@code userId} / {@code userName} /
 * {@code tenantId} / {@code status} / {@code expiresAt}，调用方以具体类型存取即可。</p>
 *
 * <p>TTL 60 秒。密钥生成、吊销、启停后必须由控制面主动调用 {@link #delete(String)}，
 * 否则最坏情况下旧密钥在 TTL 内仍然可用。</p>
 *
 * @author jiugai
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class McpUserApiKeyCache {

    private final RedisCacheHelper cacheHelper;

    /**
     * 密钥校验结果缓存时长（秒）：60 秒，与开发文档 4.1 节一致
     */
    private static final long REDIS_TIMEOUT = 60L;

    /**
     * 缓存前缀：密钥校验结果，key = uc:cache:mcp:key:{keyHash}
     */
    private static final String REDIS_KEY_PREFIX = "uc:cache:mcp:key:";

    public String getRedisKey(String keyHash) {
        return REDIS_KEY_PREFIX + keyHash;
    }

    public <T> void set(String keyHash, T value) {
        if (StringUtils.isBlank(keyHash)) {
            return;
        }
        String key = getRedisKey(keyHash);
        if (value == null) {
            cacheHelper.delete(key);
            return;
        }
        cacheHelper.set(key, JSON.toJSONString(value), REDIS_TIMEOUT, TimeUnit.SECONDS);
    }

    public <T> T get(String keyHash, Class<T> clazz) {
        if (StringUtils.isBlank(keyHash)) {
            return null;
        }
        String json = cacheHelper.get(getRedisKey(keyHash));
        if (json == null) {
            return null;
        }
        return JSON.parseObject(json, clazz);
    }

    public void delete(String keyHash) {
        if (StringUtils.isBlank(keyHash)) {
            return;
        }
        cacheHelper.delete(getRedisKey(keyHash));
    }
}
