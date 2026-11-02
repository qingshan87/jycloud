package com.jycloud.web.mcp.runtime.invoke;

public record McpUpstreamResponse(
        int status,
        String contentType,
        String contentDisposition,
        byte[] body) {
}
