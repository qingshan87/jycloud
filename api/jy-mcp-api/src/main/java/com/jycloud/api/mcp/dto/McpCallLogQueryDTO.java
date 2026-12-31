package com.jycloud.api.mcp.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * MCP 调用审计查询 DTO
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "MCP调用审计查询请求")
public class McpCallLogQueryDTO extends QueryRequest {

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "调用者用户ID")
    private Long userId;

    @Schema(description = "工具编码")
    private String toolCode;

    @Schema(description = "授权决策 allow/deny")
    private String decision;

    @Schema(description = "开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime startTime;

    @Schema(description = "结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime endTime;
}
