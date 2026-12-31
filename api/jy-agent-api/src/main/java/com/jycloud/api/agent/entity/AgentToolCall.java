package com.jycloud.api.agent.entity;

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
 * Agent 工具调用与人工确认记录。
 */
@Getter
@Setter
@TableName("t_agent_tool_call")
@Schema(name = "AgentToolCall", description = "Agent工具调用与人工确认记录")
public class AgentToolCall extends TenantEntity {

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

    @Schema(description = "AgentScope toolCallId")
    @TableField("agent_tool_call_id")
    private String agentToolCallId;

    @Schema(description = "工具来源 1=MCP 2=内置")
    @TableField("tool_source")
    private Integer toolSource;

    @Schema(description = "工具目录ID")
    @TableField("tool_id")
    private Long toolId;

    @Schema(description = "工具编码快照")
    @TableField("tool_code")
    private String toolCode;

    @Schema(description = "工具名称快照")
    @TableField("tool_name")
    private String toolName;

    @Schema(description = "权限决策 1=允许 2=执行前确认 3=拒绝")
    @TableField("permission_decision")
    private Integer permissionDecision;

    @Schema(description = "状态 0=等待 1=待确认 2=执行中 3=成功 4=拒绝 5=失败 6=取消 7=确认过期")
    @TableField("status")
    private Integer status;

    @Schema(description = "脱敏参数摘要")
    @TableField("args_summary")
    private String argsSummary;

    @Schema(description = "确认恢复所需的加密原始参数")
    @TableField("args_cipher")
    private String argsCipher;

    @Schema(description = "参数SHA-256")
    @TableField("args_hash")
    private String argsHash;

    @Schema(description = "脱敏结果摘要")
    @TableField("result_summary")
    private String resultSummary;

    @Schema(description = "请求确认时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("approval_requested_at")
    private LocalDateTime approvalRequestedAt;

    @Schema(description = "确认过期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("approval_expires_at")
    private LocalDateTime approvalExpiresAt;

    @Schema(description = "确认人ID")
    @TableField("approved_by")
    private Long approvedBy;

    @Schema(description = "确认时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("approved_at")
    private LocalDateTime approvedAt;

    @Schema(description = "确认备注")
    @TableField("approval_comment")
    private String approvalComment;

    @Schema(description = "脱敏错误码")
    @TableField("error_code")
    private String errorCode;

    @Schema(description = "脱敏错误摘要")
    @TableField("error_message")
    private String errorMessage;

    @Schema(description = "开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("started_at")
    private LocalDateTime startedAt;

    @Schema(description = "结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("finished_at")
    private LocalDateTime finishedAt;

    @Schema(description = "执行耗时")
    @TableField("duration_ms")
    private Integer durationMs;
}
