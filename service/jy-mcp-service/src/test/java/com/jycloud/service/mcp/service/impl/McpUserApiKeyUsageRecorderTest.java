package com.jycloud.service.mcp.service.impl;

import com.jycloud.api.mcp.entity.McpUserApiKey;
import com.jycloud.service.mcp.repository.mapper.McpUserApiKeyMapper;
import org.junit.jupiter.api.Test;
import org.springframework.scheduling.annotation.Async;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class McpUserApiKeyUsageRecorderTest {

    @Test
    void shouldUpdateLastUsedThroughAsyncRecorder() throws NoSuchMethodException {
        McpUserApiKeyMapper mapper = mock(McpUserApiKeyMapper.class);
        McpUserApiKeyUsageRecorder recorder = new McpUserApiKeyUsageRecorder(mapper);
        McpUserApiKey entity = new McpUserApiKey();
        entity.setId(1L);
        entity.setKeyHash("a".repeat(64));

        recorder.updateLastUsed(entity);

        verify(mapper).updateLastUsedIfNecessary(
                eq(1L), eq(entity.getKeyHash()), any(LocalDateTime.class), any(LocalDateTime.class));
        assertNotNull(McpUserApiKeyUsageRecorder.class
                .getMethod("updateLastUsed", McpUserApiKey.class)
                .getAnnotation(Async.class));
    }
}
