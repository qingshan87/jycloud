package com.jycloud.api.agent.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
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
 * Agent 定义。
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("t_agent_definition")
@Schema(name = "AgentDefinition", description = "Agent定义")
public class AgentDefinition extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户内稳定编码")
    @TableField("agent_code")
    private String agentCode;

    @Schema(description = "Agent名称")
    @TableField("agent_name")
    private String agentName;

    @Schema(description = "Agent简介")
    @TableField(value = "description", updateStrategy = FieldStrategy.ALWAYS)
    private String description;

    @Schema(description = "图标地址或标识")
    @TableField(value = "icon", updateStrategy = FieldStrategy.ALWAYS)
    private String icon;

    @Schema(description = "负责人用户ID")
    @TableField("owner_user_id")
    private Long ownerUserId;

    @Schema(description = "使用范围 1=指定授权 2=租户公开")
    @TableField("access_mode")
    private Integer accessMode;

    @Schema(description = "状态 0=草稿 1=已发布 2=已停用")
    @TableField("status")
    private Integer status;

    @Schema(description = "排序")
    @TableField("sort")
    private Integer sort;

}
