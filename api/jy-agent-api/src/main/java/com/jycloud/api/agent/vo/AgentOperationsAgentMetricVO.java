package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Agent 运营排行。
 */
@Data
@Schema(name = "AgentOperationsAgentMetricVO", description = "Agent运营排行")
public class AgentOperationsAgentMetricVO {

    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "Agent名称")
    private String agentName;

    @Schema(description = "活跃用户数")
    private Long userCount;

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

    @Schema(description = "总Token")
    private Long totalTokens;

    @Schema(description = "平均运行耗时毫秒")
    private Long averageDurationMs;
}
