package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Agent 维度运行统计。
 */
@Data
@Schema(name = "AgentRunAgentMetricVO", description = "Agent维度运行统计")
public class AgentRunAgentMetricVO {

    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "Agent名称")
    private String agentName;

    @Schema(description = "运行次数")
    private Long runCount;

    @Schema(description = "成功次数")
    private Long successCount;

    @Schema(description = "失败和中断次数")
    private Long failedCount;

    @Schema(description = "总Token数")
    private Long totalTokens;

    @Schema(description = "平均运行耗时毫秒")
    private Long averageDurationMs;
}
