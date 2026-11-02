package com.jycloud.api.mcp.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * MCP API Key 创建结果
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Data
@Schema(description = "MCP API Key创建结果")
public class McpUserApiKeySecretVo {

    @Schema(description = "密钥ID")
    private Long id;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "密钥备注")
    private String keyName;

    @Schema(description = "完整API Key，仅在创建或显式查看时返回")
    private String apiKey;

    @Schema(description = "过期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime expiresAt;

}
