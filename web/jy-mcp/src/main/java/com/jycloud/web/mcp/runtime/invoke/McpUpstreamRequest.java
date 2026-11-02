package com.jycloud.web.mcp.runtime.invoke;

import java.util.Map;

public record McpUpstreamRequest(
        String path,
        Map<String, String> query,
        Map<String, String> headers,
        Object body,
        Map<String, String> form) {
}
