package com.jycloud.gateway.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "sys.mcp.auth")
public class McpAuthProperties {

    private boolean enabled = true;
    private List<String> pathPatterns = List.of("/jy-mcp/mcp", "/jy-mcp/mcp/**");
    private String serviceUrl = "http://jy-mcp";
    private Duration timeout = Duration.ofSeconds(3);
}
