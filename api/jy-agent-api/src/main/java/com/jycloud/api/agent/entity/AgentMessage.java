package com.jycloud.api.agent.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.jycloud.tool.common.base.TenantEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * Agent会话最终消息
 * </p>
 *
 * @author jycloud
 * @since 2026-11-10
 */
@Getter
@Setter
@TableName("t_agent_message")
@Schema(name = "AgentMessage", description = "Agent会话最终消息")
public class AgentMessage extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键（雪花ID）")
    @TableId("id")
    private Long id;

    @Schema(description = "用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "会话ID")
    @TableField("session_id")
    private Long sessionId;

    @Schema(description = "运行ID")
    @TableField("run_id")
    private Long runId;

    @Schema(description = "AgentScope回复ID")
    @TableField("agent_reply_id")
    private String agentReplyId;

    @Schema(description = "会话内顺序号")
    @TableField("sequence_no")
    private Integer sequenceNo;

    @Schema(description = "消息角色 1=用户 2=助手")
    @TableField("message_role")
    private Integer messageRole;

    @Schema(description = "内容格式 1=文本 2=Markdown 3=JSON")
    @TableField("content_format")
    private Integer contentFormat;

    @Schema(description = "最终消息内容")
    @TableField("content")
    private String content;

}
