package com.jycloud.api.agent.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.tool.common.base.TenantEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * <p>
 * Agent运行记录
 * </p>
 *
 * @author jycloud
 * @since 2026-11-10
 */
@Getter
@Setter
@TableName("t_agent_run")
@Schema(name = "AgentRun", description = "Agent运行记录")
public class AgentRun extends TenantEntity {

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

    @Schema(description = "请求链路ID")
    @TableField("request_id")
    private String requestId;

    @Schema(description = "AgentScope回复ID")
    @TableField("agent_reply_id")
    private String agentReplyId;

    @Schema(description = "Agent定义ID")
    @TableField("agent_id")
    private Long agentId;

    @Schema(description = "Agent版本ID")
    @TableField("agent_version_id")
    private Long agentVersionId;

    @Schema(description = "模型接入配置ID")
    @TableField("model_config_id")
    private Long modelConfigId;

    @Schema(description = "模型名称快照")
    @TableField("model_name")
    private String modelName;

    @Schema(description = "运行状态 0=运行中 1=成功 2=失败 3=取消 4=中断")
    @TableField("status")
    private Integer status;

    @Schema(description = "Agent生成原因")
    @TableField("generate_reason")
    private String generateReason;

    @Schema(description = "输入Token")
    @TableField("input_tokens")
    private Integer inputTokens;

    @Schema(description = "输出Token")
    @TableField("output_tokens")
    private Integer outputTokens;

    @Schema(description = "运行耗时")
    @TableField("duration_ms")
    private Integer durationMs;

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

}
