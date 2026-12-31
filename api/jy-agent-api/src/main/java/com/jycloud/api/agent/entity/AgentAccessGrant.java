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
 * <p>
 * Agent指定授权
 * </p>
 *
 * @author jycloud
 * @since 2026-11-09
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("t_agent_access_grant")
@Schema(name = "AgentAccessGrant", description = "Agent指定授权")
public class AgentAccessGrant extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键（雪花ID）")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "Agent定义ID")
    @TableField("agent_id")
    private Long agentId;

    @Schema(description = "授权对象类型 1=用户 2=角色 3=部门")
    @TableField("subject_type")
    private Integer subjectType;

    @Schema(description = "授权对象ID")
    @TableField("subject_id")
    private Long subjectId;

}
