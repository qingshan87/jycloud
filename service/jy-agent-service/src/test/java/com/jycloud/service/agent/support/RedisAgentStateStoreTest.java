package com.jycloud.service.agent.support;

import com.jycloud.service.agent.config.AgentStateProperties;
import io.agentscope.core.state.AgentState;
import io.agentscope.core.state.VersionedState;
import io.agentscope.core.util.JsonUtils;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.HashOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Redis AgentStateStore 适配器测试。
 */
class RedisAgentStateStoreTest {

    @SuppressWarnings("unchecked")
    @Test
    void shouldReadVersionedAgentState() {
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class, RETURNS_DEEP_STUBS);
        HashOperations<String, Object, Object> hashOperations = mock(HashOperations.class);
        when(redisTemplate.opsForHash()).thenReturn(hashOperations);
        AgentState state = AgentState.builder()
                .userId("000001:9")
                .sessionId("4001")
                .replyId("reply-1")
                .build();
        when(hashOperations.multiGet(anyString(), anyList())).thenReturn(List.of(
                JsonUtils.getJsonCodec().toJson(state),
                "3"));
        RedisAgentStateStore store = new RedisAgentStateStore(
                redisTemplate, new AgentStateProperties());

        VersionedState<AgentState> result = store.getVersioned(
                "000001:9", "4001", "agent", AgentState.class);

        assertThat(result.isPresent()).isTrue();
        assertThat(result.version()).isEqualTo(3);
        assertThat(result.value().getReplyId()).isEqualTo("reply-1");
    }
}
