package com.jycloud.api.agent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jycloud.tool.common.base.TenantEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户个人项目。
 */
@Getter
@Setter
@TableName("t_agent_project")
@Schema(name = "AgentProject", description = "用户个人项目")
public class AgentProject extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键（雪花ID）")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "所属用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "项目名称")
    @TableField("project_name")
    private String projectName;

    @Schema(description = "项目说明")
    @TableField("description")
    private String description;

    @Schema(description = "状态 0=停用 1=启用")
    @TableField("status")
    private Integer status;
}
