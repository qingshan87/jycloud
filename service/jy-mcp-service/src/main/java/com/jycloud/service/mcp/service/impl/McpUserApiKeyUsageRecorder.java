package com.jycloud.service.mcp.service.impl;

import com.jycloud.api.mcp.entity.McpUserApiKey;
import com.jycloud.service.mcp.repository.mapper.McpUserApiKeyMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * MCP API Key 使用记录器。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class McpUserApiKeyUsageRecorder {

    private static final Duration UPDATE_INTERVAL = Duration.ofSeconds(60);

    private final McpUserApiKeyMapper mapper;

    /**
     * 异步更新最近使用时间，避免审计辅助字段影响鉴权响应耗时。
     */
    @Async
    public void updateLastUsed(McpUserApiKey entity) {
        if (entity == null || entity.getId() == null || entity.getKeyHash() == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        try {
            mapper.updateLastUsedIfNecessary(
                    entity.getId(), entity.getKeyHash(), now, now.minus(UPDATE_INTERVAL));
        } catch (Exception e) {
            // 最近使用时间属于审计辅助信息，不应影响认证主链路。
            log.warn("【MCP API Key】更新最近使用时间失败, keyId={}", entity.getId(), e);
        }
    }
}
