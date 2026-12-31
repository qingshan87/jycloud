package com.jycloud.service.agent.support;

import com.jycloud.service.agent.config.AgentStateProperties;
import com.jycloud.tool.common.exception.SysException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.RedisScript;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Redis 会话锁测试。
 */
class AgentSessionLockManagerTest {

    private AgentSessionLockManager manager;

    @AfterEach
    void tearDown() {
        if (manager != null) {
            manager.close();
        }
    }

    @Test
    void shouldRejectConcurrentSessionLock() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenReturn(false);
        manager = new AgentSessionLockManager(redisTemplate, new AgentStateProperties());

        assertThatThrownBy(() -> manager.lock("000001", 9L, 4001L))
                .isInstanceOf(SysException.class)
                .hasMessageContaining("当前会话正在处理");
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldReleaseAcquiredSessionLockWithTokenCheck() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        ValueOperations<String, String> valueOperations = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), any(Duration.class)))
                .thenReturn(true);
        when(redisTemplate.execute(
                any(RedisScript.class), any(List.class), anyString()))
                .thenReturn(1L);
        manager = new AgentSessionLockManager(redisTemplate, new AgentStateProperties());

        AgentSessionLockManager.LockHandle handle = manager.lock("000001", 9L, 4001L);
        handle.close();

        assertThat(handle).isNotNull();
        verify(redisTemplate).execute(
                any(RedisScript.class), any(List.class), anyString());
    }
}
