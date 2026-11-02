package com.jycloud.web.mcp.runtime.audit;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.jycloud.api.mcp.entity.McpCallLog;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.service.mcp.service.McpCallLogService;
import com.jycloud.service.mcp.support.McpApiKeyCipher;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.util.CommonUtil;
import com.jycloud.web.mcp.runtime.McpRequestContext;
import com.jycloud.web.mcp.runtime.registry.McpToolRegistry;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * MCP 审计旁路。只记录脱敏摘要，不保存完整请求或响应正文。
 */
@Component
@RequiredArgsConstructor
public class McpCallLogAuditor {

    private static final int SUMMARY_LIMIT = 1024;
    private static final Pattern SENSITIVE_KEY = Pattern.compile(
            "(?i).*(password|passwd|secret|token|authorization|mobile|phone|idcard|bankcard).*");

    private final McpCallLogService callLogService;
    private final McpToolRegistry toolRegistry;
    private final McpApiKeyCipher cipher;

    public void recordDeny(String toolCode, String reason) {
        McpTool tool = toolRegistry.get(toolCode);
        McpCallLog log = baseLog(toolCode, tool);
        log.setDecision("deny");
        log.setDenyReason(StringUtils.abbreviate(reason, 512));
        callLogService.record(log);
    }

    public void recordInvocation(McpTool tool, Map<String, Object> arguments, Integer httpStatus,
                                 long durationMs, String response, Throwable error) {
        McpCallLog log = baseLog(tool.getToolCode(), tool);
        log.setDecision("allow");
        log.setArgsSummary(summary(arguments));
        log.setHttpStatus(httpStatus);
        log.setDurationMs(Math.toIntExact(Math.min(durationMs, Integer.MAX_VALUE)));
        if (response != null) {
            String masked = maskValue(response);
            log.setResponseSummary(StringUtils.abbreviate(masked, SUMMARY_LIMIT));
            log.setResponseSizeBytes((long) response.getBytes(StandardCharsets.UTF_8).length);
            log.setResponseHash(cipher.sha256(response));
        }
        if (error != null) {
            log.setErrorCode(error.getClass().getSimpleName());
            log.setErrorMessage(StringUtils.abbreviate(StringUtils.defaultString(error.getMessage()), 512));
        }
        callLogService.record(log);
    }

    private McpCallLog baseLog(String toolCode, McpTool tool) {
        LoginVal caller = UserContext.get();
        McpRequestContext.Metadata metadata = McpRequestContext.get();
        McpCallLog log = new McpCallLog();
        log.setRequestId(caller == null ? null : caller.getTraceId());
        log.setUserId(caller == null || StringUtils.isBlank(caller.getUserId())
                ? null : CommonUtil.stringToLong(caller.getUserId()));
        log.setUserName(caller == null ? null : caller.getUserName());
        log.setTenantId(caller == null ? null : caller.getTenantId());
        log.setToolId(tool == null ? null : tool.getId());
        log.setToolCode(toolCode);
        log.setToolName(tool == null ? null : tool.getToolName());
        log.setApiKeyId(metadata == null ? null : metadata.apiKeyId());
        log.setClientName(metadata == null ? null : metadata.clientName());
        log.setUserAgent(metadata == null ? null : StringUtils.abbreviate(metadata.userAgent(), 512));
        return log;
    }

    private String summary(Object value) {
        if (value == null) {
            return null;
        }
        return StringUtils.abbreviate(maskJson(value), SUMMARY_LIMIT);
    }

    private String maskJson(Object value) {
        if (value instanceof Map<?, ?> map) {
            JSONObject masked = new JSONObject();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                masked.put(key, SENSITIVE_KEY.matcher(key).matches() ? "***" : maskValue(entry.getValue()));
            }
            return masked.toJSONString();
        }
        return maskValue(value);
    }

    private String maskValue(Object value) {
        if (value instanceof Map<?, ?> map) {
            return maskJson(map);
        }
        if (value instanceof Iterable<?> iterable) {
            JSONArray array = new JSONArray();
            iterable.forEach(item -> array.add(maskValue(item)));
            return array.toJSONString();
        }
        return StringUtils.defaultString(String.valueOf(value));
    }
}
