package com.jycloud.api.mcp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.Range;

/**
 * MCP 状态变更 DTO
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Data
@Schema(description = "MCP状态变更请求")
public class McpStatusDTO {

    @NotNull(message = "状态不能为空")
    @Range(min = 0, max = 1, message = "状态仅支持0或1")
    @Schema(description = "状态 0禁用 1启用")
    private Byte status;
}
