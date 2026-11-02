package com.jycloud.api.mcp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 网关向 MCP 服务发起 API Key 校验的请求。
 */
@Data
@Schema(name = "McpApiKeyVerifyDTO", description = "MCP API Key 校验请求")
public class McpApiKeyVerifyDTO {

    @Schema(description = "客户端提交的原始 API Key")
    private String apiKey;
}
