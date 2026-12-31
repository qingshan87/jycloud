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
 * 用户个人项目上下文。
 */
@Getter
@Setter
@TableName("t_agent_project_context")
@Schema(name = "AgentProjectContext", description = "用户个人项目上下文")
public class AgentProjectContext extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键（雪花ID）")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "所属用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "项目ID")
    @TableField("project_id")
    private Long projectId;

    @Schema(description = "类型 1=事实 2=偏好 3=任务摘要 4=产物 5=引用")
    @TableField("context_type")
    private Integer contextType;

    @Schema(description = "上下文标题")
    @TableField("title")
    private String title;

    @Schema(description = "上下文内容")
    @TableField("content")
    private String content;

    @Schema(description = "内容SHA-256")
    @TableField("content_hash")
    private String contentHash;

    @Schema(description = "来源AgentID")
    @TableField("source_agent_id")
    private Long sourceAgentId;

    @Schema(description = "来源会话ID")
    @TableField("source_session_id")
    private Long sourceSessionId;

    @Schema(description = "来源消息ID")
    @TableField("source_message_id")
    private Long sourceMessageId;

    @Schema(description = "过期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("expires_at")
    private LocalDateTime expiresAt;

    @Schema(description = "状态 0=停用 1=有效 2=待确认")
    @TableField("status")
    private Integer status;
}
