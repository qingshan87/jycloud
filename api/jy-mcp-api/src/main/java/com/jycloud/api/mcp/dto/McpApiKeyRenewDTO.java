package com.jycloud.api.mcp.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Future;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * MCP API Key 续期 DTO
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Data
@Schema(description = "MCP API Key续期请求")
public class McpApiKeyRenewDTO {

    @Future(message = "过期时间必须晚于当前时间")
    @Schema(description = "新的过期时间，为空表示改为长期有效")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime expiresAt;
}
