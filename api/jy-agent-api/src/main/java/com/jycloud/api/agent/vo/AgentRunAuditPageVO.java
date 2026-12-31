package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Agent 运行审计列表项。
 */
@Data
@Schema(name = "AgentRunAuditPageVO", description = "Agent运行审计列表项")
public class AgentRunAuditPageVO {

    @Schema(description = "运行ID")
    private Long id;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "用户名称")
    private String userName;

    @Schema(description = "会话ID")
    private Long sessionId;

    @Schema(description = "会话标题")
    private String sessionTitle;

    @Schema(description = "项目ID；为空表示普通会话")
    private Long projectId;

    @Schema(description = "请求链路ID")
    private String requestId;

    @Schema(description = "AgentScope回复ID")
    private String agentReplyId;

    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "Agent名称快照")
    private String agentName;

    @Schema(description = "Agent版本ID")
    private Long agentVersionId;

    @Schema(description = "Agent版本号")
    private Integer versionNo;

    @Schema(description = "模型接入配置ID")
    private Long modelConfigId;

    @Schema(description = "模型接入配置名称")
    private String modelConfigName;

    @Schema(description = "模型名称")
    private String modelName;

    @Schema(description = "运行状态 0=运行中 1=成功 2=失败 3=取消 4=中断")
    private Integer status;

    @Schema(description = "Agent生成原因或上下文标记")
    private String generateReason;

    @Schema(description = "输入Token")
    private Integer inputTokens;

    @Schema(description = "输出Token")
    private Integer outputTokens;

    @Schema(description = "总Token")
    private Long totalTokens;

    @Schema(description = "运行耗时毫秒")
    private Integer durationMs;

    @Schema(description = "脱敏错误码")
    private String errorCode;

    @Schema(description = "脱敏错误摘要")
    private String errorMessage;

    @Schema(description = "开始时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime startedAt;

    @Schema(description = "结束时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime finishedAt;
}
