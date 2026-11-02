package com.jycloud.web.mcp.runtime;

public final class McpRequestContext {

    private static final ThreadLocal<Metadata> CONTEXT = new ThreadLocal<>();

    private McpRequestContext() {
    }

    public static void set(Long apiKeyId, String clientName, String userAgent) {
        CONTEXT.set(new Metadata(apiKeyId, clientName, userAgent));
    }

    public static Metadata get() {
        return CONTEXT.get();
    }

    public static void clear() {
        CONTEXT.remove();
    }

    public record Metadata(Long apiKeyId, String clientName, String userAgent) {
    }
}
