package com.jycloud.api.agent.entity;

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
 * Agent 版本工具绑定。
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("t_agent_version_tool")
@Schema(name = "AgentVersionTool", description = "Agent版本工具绑定")
public class AgentVersionTool extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "Agent版本ID")
    @TableField("agent_version_id")
    private Long agentVersionId;

    @Schema(description = "工具来源 1=MCP 2=内置")
    @TableField("tool_source")
    private Integer toolSource;

    @Schema(description = "工具目录ID，内置工具可为空")
    @TableField("tool_id")
    private Long toolId;

    @Schema(description = "工具编码快照")
    @TableField("tool_code")
    private String toolCode;

    @Schema(description = "工具名称快照")
    @TableField("tool_name")
    private String toolName;

    @Schema(description = "执行方式 1=自动执行 2=执行前确认")
    @TableField("execution_mode")
    private Integer executionMode;

}
