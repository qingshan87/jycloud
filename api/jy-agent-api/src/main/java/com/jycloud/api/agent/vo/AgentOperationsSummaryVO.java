package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 智能体运营核心指标。
 */
@Data
@Schema(name = "AgentOperationsSummaryVO", description = "智能体运营核心指标")
public class AgentOperationsSummaryVO {

    @Schema(description = "Agent总数")
    private Long totalAgents;

    @Schema(description = "已发布Agent数")
    private Long publishedAgents;

    @Schema(description = "草稿Agent数")
    private Long draftAgents;

    @Schema(description = "已停用Agent数")
    private Long disabledAgents;

    @Schema(description = "公开Agent数")
    private Long publicAgents;

    @Schema(description = "指定授权Agent数")
    private Long grantedAgents;

    @Schema(description = "活跃用户数")
    private Long activeUsers;

    @Schema(description = "活跃会话数")
    private Long sessionCount;

    @Schema(description = "运行次数")
    private Long runCount;

    @Schema(description = "成功运行数")
    private Long successCount;

    @Schema(description = "失败和中断运行数")
    private Long failedCount;

    @Schema(description = "成功率百分比")
    private BigDecimal successRate;

    @Schema(description = "输入Token")
    private Long inputTokens;

    @Schema(description = "输出Token")
    private Long outputTokens;

    @Schema(description = "总Token")
    private Long totalTokens;

    @Schema(description = "平均运行耗时毫秒")
    private Long averageDurationMs;
}
