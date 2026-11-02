package com.jycloud.api.mcp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Set;

/**
 * MCP 角色工具授权保存 DTO
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Data
@Schema(description = "MCP角色工具授权请求")
public class McpRoleToolSaveDTO {

    @Schema(description = "租户ID，仅超级管理员可指定")
    private String tenantId;

    @NotNull(message = "角色ID不能为空")
    @Schema(description = "角色ID")
    private Long roleId;

    @Schema(description = "工具ID集合")
    private Set<Long> toolIds;
}
