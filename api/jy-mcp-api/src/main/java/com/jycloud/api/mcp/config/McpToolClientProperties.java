package com.jycloud.api.mcp.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * MCP 工具内部客户端配置。
 */
@Data
@ConfigurationProperties(prefix = "jy.mcp.client")
public class McpToolClientProperties {

    private String baseUrl = "http://jy-mcp";

    private Duration connectTimeout = Duration.ofSeconds(5);

    private Duration readTimeout = Duration.ofSeconds(30);
}
