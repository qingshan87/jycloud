package com.jycloud.api.mcp.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * MCP API Key 创建 DTO
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Data
@Schema(description = "MCP API Key创建请求")
public class McpApiKeyCreateDTO {

    @NotNull(message = "用户ID不能为空")
    @Positive(message = "用户ID必须为正数")
    @Schema(description = "用户ID")
    private Long userId;

    @Size(max = 64, message = "密钥备注不能超过64个字符")
    @Schema(description = "密钥备注")
    private String keyName;

    @Future(message = "过期时间必须晚于当前时间")
    @Schema(description = "过期时间，为空表示长期有效")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime expiresAt;
}
