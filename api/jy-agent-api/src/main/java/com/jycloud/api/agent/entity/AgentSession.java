package com.jycloud.api.agent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.tool.common.base.TenantEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * <p>
 * Agent会话
 * </p>
 *
 * @author jycloud
 * @since 2026-11-10
 */
@Getter
@Setter
@TableName("t_agent_session")
@Schema(name = "AgentSession", description = "Agent会话")
public class AgentSession extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键（雪花ID）")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "Agent定义ID")
    @TableField("agent_id")
    private Long agentId;

    @Schema(description = "固化Agent版本ID")
    @TableField("agent_version_id")
    private Long agentVersionId;

    @Schema(description = "项目模式下的项目ID")
    @TableField("project_id")
    private Long projectId;

    @Schema(description = "会话标题")
    @TableField("title")
    private String title;

    @Schema(description = "状态 0=进行中 1=已结束 2=已归档")
    @TableField("status")
    private Integer status;

    @Schema(description = "最近消息时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("last_message_at")
    private LocalDateTime lastMessageAt;

    @Schema(description = "结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("closed_at")
    private LocalDateTime closedAt;

}
