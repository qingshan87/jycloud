package com.jycloud.service.agent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * Agent 内部 MCP 运行时配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "jy-agent.mcp")
public class AgentMcpProperties {

    /** 内部 MCP Streamable HTTP 地址。 */
    private String serverUrl = "http://127.0.0.1:6004/mcp";

    /** MCP 初始化超时时间。 */
    private Duration initializationTimeout = Duration.ofSeconds(10);

    /** MCP 请求超时时间。 */
    private Duration requestTimeout = Duration.ofSeconds(30);
}
