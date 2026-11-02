package com.jycloud.service.mcp.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;

/**
 * MCP 服务运行时配置。
 */
@Data
@Component
@ConfigurationProperties(prefix = "sys.mcp")
public class McpProperties {

    private boolean authEnabled = true;
    private Duration permissionCacheTtl = Duration.ofSeconds(60);
    private String apiKeySecret = "change-me";
    private Upstream upstream = new Upstream();

    @Data
    public static class Upstream {
        private Duration connectTimeout = Duration.ofSeconds(5);
        private Duration readTimeout = Duration.ofSeconds(30);
    }
}
