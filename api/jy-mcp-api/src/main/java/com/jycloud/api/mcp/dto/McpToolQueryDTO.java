package com.jycloud.api.mcp.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * MCP 工具查询 DTO
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "MCP工具查询请求")
public class McpToolQueryDTO extends QueryRequest {

    @Schema(description = "工具编码")
    private String toolCode;

    @Schema(description = "工具名称")
    private String toolName;

    @Schema(description = "所属业务系统ID")
    private String clientId;

    @Schema(description = "上游请求方法")
    private String httpMethod;

    @Schema(description = "内部服务名")
    private String targetService;

    @Schema(description = "工具编码、名称或描述关键字")
    private String keyword;

    @Schema(description = "上游类型")
    private Byte targetType;

    @Schema(description = "状态 0禁用 1启用")
    private Byte status;
}
