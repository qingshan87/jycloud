package com.jycloud.service.agent.support;

import com.jycloud.service.agent.config.AgentStateProperties;
import com.jycloud.tool.common.exception.SysException;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 基于 Redis 的 Agent 会话分布式锁。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentSessionLockManager {

    private static final DefaultRedisScript<Long> RELEASE_SCRIPT =
            new DefaultRedisScript<>("""
                    if redis.call('GET', KEYS[1]) == ARGV[1] then
                        return redis.call('DEL', KEYS[1])
                    end
                    return 0
                    """, Long.class);

    private static final DefaultRedisScript<Long> RENEW_SCRIPT =
            new DefaultRedisScript<>("""
                    if redis.call('GET', KEYS[1]) == ARGV[1] then
                        return redis.call('EXPIRE', KEYS[1], ARGV[2])
                    end
                    return 0
                    """, Long.class);

    private final StringRedisTemplate redisTemplate;
    private final AgentStateProperties properties;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(
            2,
            runnable -> {
                Thread thread = new Thread(runnable, "agent-session-lock-renew");
                thread.setDaemon(true);
                return thread;
            });

    /**
     * 获取会话锁，失败时立即报错，不进行无界等待。
     *
     * @param tenantId 租户ID
     * @param userId 用户ID
     * @param sessionId 会话ID
     * @return 锁句柄
     */
    public LockHandle lock(String tenantId, Long userId, Long sessionId) {
        String key = lockKey(tenantId, userId, sessionId);
        String token = UUID.randomUUID().toString();
        try {
            Boolean acquired = redisTemplate.opsForValue().setIfAbsent(
                    key, token, properties.getLockTimeout());
            if (!Boolean.TRUE.equals(acquired)) {
                throw new SysException("当前会话正在处理其他请求，请稍后再试");
            }
            return new LockHandle(key, token);
        } catch (SysException e) {
            throw e;
        } catch (Exception e) {
            throw new SysException("获取会话运行锁失败，请检查Redis服务");
        }
    }

    @PreDestroy
    public void close() {
        scheduler.shutdownNow();
    }

    private String lockKey(String tenantId, Long userId, Long sessionId) {
        String identity = tenantId + ":" + userId + ":" + sessionId;
        String encoded = Base64.getUrlEncoder().withoutPadding()
                .encodeToString(identity.getBytes(StandardCharsets.UTF_8));
        return properties.getKeyPrefix() + ":lock:session:" + encoded;
    }

    /**
     * 会话锁句柄。
     */
    public final class LockHandle implements AutoCloseable {

        private final String key;
        private final String token;
        private final AtomicBoolean closed = new AtomicBoolean();
        private final ScheduledFuture<?> renewal;

        private LockHandle(String key, String token) {
            this.key = key;
            this.token = token;
            long interval = Math.max(properties.getLockRenewInterval().toMillis(), 1000);
            this.renewal = scheduler.scheduleAtFixedRate(
                    this::renew, interval, interval, TimeUnit.MILLISECONDS);
        }

        private void renew() {
            if (closed.get()) {
                return;
            }
            try {
                Long renewed = redisTemplate.execute(
                        RENEW_SCRIPT,
                        List.of(key),
                        token,
                        String.valueOf(properties.getLockTimeout().toSeconds()));
                if (renewed == null || renewed == 0) {
                    log.warn("Agent会话锁续期失败，锁可能已过期");
                }
            } catch (Exception e) {
                log.warn("Agent会话锁续期异常，errorType={}", e.getClass().getSimpleName());
            }
        }

        @Override
        public void close() {
            if (!closed.compareAndSet(false, true)) {
                return;
            }
            renewal.cancel(false);
            try {
                redisTemplate.execute(RELEASE_SCRIPT, List.of(key), token);
            } catch (Exception e) {
                log.warn("释放Agent会话锁异常，errorType={}", e.getClass().getSimpleName());
            }
        }
    }
}
