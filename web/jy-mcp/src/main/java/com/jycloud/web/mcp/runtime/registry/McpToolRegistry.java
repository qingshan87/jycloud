package com.jycloud.web.mcp.runtime.registry;

import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.service.mcp.event.McpToolChangedEvent;
import com.jycloud.service.mcp.service.McpToolService;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@Component
@RequiredArgsConstructor
public class McpToolRegistry {

    private final McpToolService toolService;

    private volatile Map<String, McpTool> enabledTools = Map.of();

    @PostConstruct
    public void init() {
        reload();
    }

    public synchronized void reload() {
        try {
            Map<String, McpTool> snapshot = new LinkedHashMap<>();
            for (McpTool tool : toolService.listEnabled()) {
                snapshot.put(tool.getToolCode(), tool);
            }
            enabledTools = Map.copyOf(snapshot);
            log.info("【MCP】工具注册表已加载，启用工具数={}", enabledTools.size());
        } catch (Exception e) {
            log.warn("【MCP】工具注册表加载失败，保持当前快照 {} 个：{}",
                    enabledTools.size(), e.getMessage());
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onToolChanged(McpToolChangedEvent event) {
        reload();
    }

    @Scheduled(fixedDelay = 30_000)
    public void refreshScheduled() {
        reload();
    }

    public McpTool get(String toolCode) {
        return enabledTools.get(toolCode);
    }

    public Collection<McpTool> snapshot() {
        return enabledTools.values();
    }

    public Map<String, McpTool> snapshotMap() {
        return enabledTools;
    }
}
