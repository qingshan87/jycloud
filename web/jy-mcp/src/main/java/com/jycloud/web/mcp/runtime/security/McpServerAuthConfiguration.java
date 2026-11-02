package com.jycloud.web.mcp.runtime.security;

import com.jycloud.web.mcp.runtime.audit.McpCallLogAuditor;
import io.modelcontextprotocol.spec.McpStatelessServerTransport;
import org.springframework.ai.mcp.server.webmvc.transport.WebMvcStatelessServerTransport;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
@ConditionalOnProperty(prefix = "sys.mcp", name = "auth-enabled", havingValue = "true", matchIfMissing = true)
public class McpServerAuthConfiguration {

    @Bean
    @Primary
    @ConditionalOnProperty(prefix = "spring.ai.mcp.server", name = "protocol", havingValue = "STATELESS")
    public McpStatelessServerTransport mcpStatelessServerTransport(
            WebMvcStatelessServerTransport delegate,
            McpToolAuthorizer authorizer,
            McpCallLogAuditor callLogAuditor) {
        return new AuthorizationMcpStatelessServerTransport(delegate, authorizer, callLogAuditor);
    }
}
