package com.jycloud.web.mcp.runtime.security;

import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.web.mcp.runtime.audit.McpCallLogAuditor;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.server.McpStatelessServerHandler;
import io.modelcontextprotocol.spec.McpSchema;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
public class McpAuthorizationHandler implements McpStatelessServerHandler {

    private final McpStatelessServerHandler delegate;
    private final McpToolAuthorizer authorizer;
    private final McpCallLogAuditor callLogAuditor;

    public McpAuthorizationHandler(McpStatelessServerHandler delegate, McpToolAuthorizer authorizer,
                                   McpCallLogAuditor callLogAuditor) {
        this.delegate = delegate;
        this.authorizer = authorizer;
        this.callLogAuditor = callLogAuditor;
    }

    @Override
    public Mono<McpSchema.JSONRPCResponse> handleRequest(McpTransportContext context,
                                                         McpSchema.JSONRPCRequest request) {
        if (McpSchema.METHOD_TOOLS_LIST.equals(request.method())) {
            return delegate.handleRequest(context, request).map(this::filterTools);
        }
        if (McpSchema.METHOD_TOOLS_CALL.equals(request.method())) {
            return handleToolsCall(context, request);
        }
        return delegate.handleRequest(context, request);
    }

    @Override
    public Mono<Void> handleNotification(McpTransportContext context,
                                         McpSchema.JSONRPCNotification notification) {
        return delegate.handleNotification(context, notification);
    }

    private Mono<McpSchema.JSONRPCResponse> handleToolsCall(McpTransportContext context,
                                                             McpSchema.JSONRPCRequest request) {
        String toolName = toolName(request);
        if (StringUtils.isBlank(toolName)) {
            return delegate.handleRequest(context, request);
        }
        LoginVal caller = UserContext.get();
        if (!authorizer.authorizedTools(caller, List.of(toolName)).contains(toolName)) {
            log.warn("【MCP授权】拒绝越权调用, userId={}, tool={}",
                    caller == null ? null : caller.getUserId(), toolName);
            callLogAuditor.recordDeny(toolName, "当前账号未被授予工具 " + toolName);
            return Mono.just(McpSchema.JSONRPCResponse.result(request.id(), deniedResult(toolName)));
        }
        return delegate.handleRequest(context, request);
    }

    private McpSchema.JSONRPCResponse filterTools(McpSchema.JSONRPCResponse response) {
        if (response.error() != null || !(response.result() instanceof McpSchema.ListToolsResult result)) {
            return response;
        }
        List<McpSchema.Tool> tools = result.tools();
        if (CollectionUtils.isEmpty(tools)) {
            return response;
        }
        LoginVal caller = UserContext.get();
        Set<String> allowed = authorizer.authorizedTools(
                caller, tools.stream().map(McpSchema.Tool::name).toList());
        List<McpSchema.Tool> filtered = tools.stream()
                .filter(tool -> allowed.contains(tool.name()))
                .toList();
        return McpSchema.JSONRPCResponse.result(response.id(),
                new McpSchema.ListToolsResult(filtered, result.nextCursor(), result.meta()));
    }

    private static String toolName(McpSchema.JSONRPCRequest request) {
        Object params = request.params();
        if (params instanceof McpSchema.CallToolRequest callToolRequest) {
            return callToolRequest.name();
        }
        if (params instanceof Map<?, ?> map && map.get("name") instanceof String name) {
            return name;
        }
        return null;
    }

    private static McpSchema.CallToolResult deniedResult(String toolName) {
        return McpSchema.CallToolResult.builder()
                .addTextContent("无权调用工具 " + toolName + "，请联系管理员授权")
                .isError(true)
                .build();
    }
}
