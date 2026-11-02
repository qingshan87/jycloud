package com.jycloud.api.mcp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jycloud.tool.common.base.TenantEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * 租户角色与 MCP 工具的显式授权关系
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("t_mcp_role_tool")
@Schema(name = "McpRoleTool", description = "MCP角色工具授权")
public class McpRoleTool extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "角色ID")
    @TableField("role_id")
    private Long roleId;

    @Schema(description = "工具ID")
    @TableField("tool_id")
    private Long toolId;
}
