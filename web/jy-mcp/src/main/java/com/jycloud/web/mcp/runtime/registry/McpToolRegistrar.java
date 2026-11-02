package com.jycloud.web.mcp.runtime.registry;

import com.alibaba.fastjson2.JSON;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.service.mcp.event.McpToolChangedEvent;
import com.jycloud.web.mcp.runtime.invoke.McpToolForwarder;
import io.modelcontextprotocol.server.McpStatelessServerFeatures;
import io.modelcontextprotocol.server.McpStatelessSyncServer;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.mcp.McpToolUtils;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.util.MimeTypeUtils;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Component
public class McpToolRegistrar {

    private final McpToolRegistry registry;
    private final McpToolForwarder forwarder;
    private final ObjectProvider<McpStatelessSyncServer> serverProvider;
    private final Map<String, String> signatures = new ConcurrentHashMap<>();
    private final Set<String> registered = ConcurrentHashMap.newKeySet();

    public McpToolRegistrar(McpToolRegistry registry,
                            McpToolForwarder forwarder,
                            ObjectProvider<McpStatelessSyncServer> serverProvider) {
        this.registry = registry;
        this.forwarder = forwarder;
        this.serverProvider = serverProvider;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        sync();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onToolChanged(McpToolChangedEvent event) {
        registry.reload();
        sync();
    }

    @Scheduled(fixedDelay = 30_000)
    public void refreshScheduled() {
        sync();
    }

    public synchronized void sync() {
        McpStatelessSyncServer server = serverProvider.getIfAvailable();
        if (server == null) {
            log.warn("【MCP】未创建 McpStatelessSyncServer，跳过动态工具注册");
            return;
        }
        Map<String, McpTool> snapshot = registry.snapshotMap();
        for (String code : Set.copyOf(registered)) {
            if (!snapshot.containsKey(code)) {
                removeQuietly(server, code);
            }
        }
        int changed = 0;
        for (McpTool tool : snapshot.values()) {
            try {
                String description = McpToolSchemaCompiler.renderDescription(tool);
                String inputSchema = McpToolSchemaCompiler.compile(tool);
                String signature = signature(tool, description, inputSchema);
                if (signature.equals(signatures.get(tool.getToolCode()))) {
                    continue;
                }
                removeQuietly(server, tool.getToolCode());
                server.addTool(specification(tool, description, inputSchema));
                registered.add(tool.getToolCode());
                signatures.put(tool.getToolCode(), signature);
                changed++;
            } catch (Exception e) {
                log.error("【MCP】工具 {} 注册失败：{}", tool.getToolCode(), e.getMessage(), e);
            }
        }
        log.info("【MCP】动态工具同步完成，变更={}，已注册={}", changed, registered.size());
    }

    private void removeQuietly(McpStatelessSyncServer server, String code) {
        try {
            server.removeTool(code);
        } catch (Exception e) {
            log.warn("【MCP】移除工具 {} 失败：{}", code, e.getMessage());
        }
        registered.remove(code);
        signatures.remove(code);
    }

    private McpStatelessServerFeatures.SyncToolSpecification specification(
            McpTool tool, String description, String inputSchema) {
        FunctionToolCallback<Map<String, Object>, String> callback = FunctionToolCallback
                .<Map<String, Object>, String>builder(tool.getToolCode(),
                        args -> forwarder.invoke(tool, args))
                .description("[" + tool.getClientId() + "] " + description)
                .inputType(Map.class)
                .inputSchema(inputSchema)
                .build();
        return McpToolUtils.toStatelessSyncToolSpecification(callback, MimeTypeUtils.APPLICATION_JSON);
    }

    private String signature(McpTool tool, String description, String inputSchema) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("toolCode", tool.getToolCode());
        values.put("toolName", tool.getToolName());
        values.put("clientId", tool.getClientId());
        values.put("targetType", tool.getTargetType());
        values.put("targetService", tool.getTargetService());
        values.put("baseUrl", tool.getBaseUrl());
        values.put("httpMethod", tool.getHttpMethod());
        values.put("urlTemplate", tool.getUrlTemplate());
        values.put("contentType", tool.getContentType());
        values.put("authType", tool.getAuthType());
        values.put("paramFields", tool.getParamFields());
        values.put("upstreamConfig", tool.getUpstreamConfig());
        values.put("responseSpec", tool.getResponseSpec());
        values.put("description", description);
        values.put("inputSchema", inputSchema);
        return JSON.toJSONString(values);
    }
}
