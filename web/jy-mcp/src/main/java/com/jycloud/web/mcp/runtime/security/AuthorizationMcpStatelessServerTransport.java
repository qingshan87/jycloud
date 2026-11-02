package com.jycloud.web.mcp.runtime.security;

import com.jycloud.web.mcp.runtime.audit.McpCallLogAuditor;
import io.modelcontextprotocol.server.McpStatelessServerHandler;
import io.modelcontextprotocol.spec.McpStatelessServerTransport;
import reactor.core.publisher.Mono;

import java.util.List;

public class AuthorizationMcpStatelessServerTransport implements McpStatelessServerTransport {

    private final McpStatelessServerTransport delegate;
    private final McpToolAuthorizer authorizer;
    private final McpCallLogAuditor callLogAuditor;

    public AuthorizationMcpStatelessServerTransport(McpStatelessServerTransport delegate,
                                                     McpToolAuthorizer authorizer,
                                                     McpCallLogAuditor callLogAuditor) {
        this.delegate = delegate;
        this.authorizer = authorizer;
        this.callLogAuditor = callLogAuditor;
    }

    @Override
    public void setMcpHandler(McpStatelessServerHandler mcpHandler) {
        delegate.setMcpHandler(new McpAuthorizationHandler(mcpHandler, authorizer, callLogAuditor));
    }

    @Override
    public Mono<Void> closeGracefully() {
        return delegate.closeGracefully();
    }

    @Override
    public void close() {
        delegate.close();
    }

    @Override
    public List<String> protocolVersions() {
        return delegate.protocolVersions();
    }
}
