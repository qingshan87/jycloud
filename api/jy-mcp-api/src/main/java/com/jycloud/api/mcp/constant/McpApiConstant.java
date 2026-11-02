package com.jycloud.api.mcp.constant;

import com.jycloud.tool.common.constant.ServiceConstant;

/**
 * MCP 网关与服务共享的协议常量。
 */
public final class McpApiConstant {

    public static final String SERVICE_NAME = ServiceConstant.MCP_NAME;

    public static final String API_KEY_VERIFY_PATH =
            ServiceConstant.CLIENT_PATH_PREFIX + "/mcp-api-key/verify";

    public static final String MCP_ENDPOINT_PATH = "/mcp";

    public static final String API_KEY_HEADER = "X-Mcp-Api-Key";

    public static final String API_KEY_ID_HEADER = "X-Mcp-Api-Key-Id";

    public static final String CLIENT_HEADER = "X-Mcp-Client";

    private McpApiConstant() {
    }
}
