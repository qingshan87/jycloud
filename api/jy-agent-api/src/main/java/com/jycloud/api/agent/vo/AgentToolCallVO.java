package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.api.agent.entity.AgentToolCall;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Agent 工具调用轨迹。
 */
@Data
@Schema(name = "AgentToolCallVO", description = "Agent工具调用轨迹")
public class AgentToolCallVO {

    @Schema(description = "工具调用记录ID")
    private Long id;

    @Schema(description = "运行ID")
    private Long runId;

    @Schema(description = "AgentScope toolCallId")
    private String agentToolCallId;

    @Schema(description = "工具来源 1=MCP 2=内置")
    private Integer toolSource;

    @Schema(description = "工具编码")
    private String toolCode;

    @Schema(description = "工具名称")
    private String toolName;

    @Schema(description = "权限决策 1=允许 2=执行前确认 3=拒绝")
    private Integer permissionDecision;

    @Schema(description = "状态 0=等待 1=待确认 2=执行中 3=成功 4=拒绝 5=失败 6=取消 7=确认过期")
    private Integer status;

    @Schema(description = "脱敏参数摘要")
    private String argsSummary;

    @Schema(description = "脱敏结果摘要")
    private String resultSummary;

    @Schema(description = "请求确认时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime approvalRequestedAt;

    @Schema(description = "确认过期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime approvalExpiresAt;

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

    @Schema(description = "执行耗时")
    private Integer durationMs;

    /**
     * 从工具调用实体转换。
     *
     * @param entity 工具调用实体
     * @return 工具调用轨迹
     */
    public static AgentToolCallVO from(AgentToolCall entity) {
        if (entity == null) {
            return null;
        }
        AgentToolCallVO vo = new AgentToolCallVO();
        vo.setId(entity.getId());
        vo.setRunId(entity.getRunId());
        vo.setAgentToolCallId(entity.getAgentToolCallId());
        vo.setToolSource(entity.getToolSource());
        vo.setToolCode(entity.getToolCode());
        vo.setToolName(entity.getToolName());
        vo.setPermissionDecision(entity.getPermissionDecision());
        vo.setStatus(entity.getStatus());
        vo.setArgsSummary(entity.getArgsSummary());
        vo.setResultSummary(entity.getResultSummary());
        vo.setApprovalRequestedAt(entity.getApprovalRequestedAt());
        vo.setApprovalExpiresAt(entity.getApprovalExpiresAt());
        vo.setErrorCode(entity.getErrorCode());
        vo.setErrorMessage(entity.getErrorMessage());
        vo.setStartedAt(entity.getStartedAt());
        vo.setFinishedAt(entity.getFinishedAt());
        vo.setDurationMs(entity.getDurationMs());
        return vo;
    }
}
