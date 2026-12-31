package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Agent 运行和 Token 汇总。
 */
@Data
@Schema(name = "AgentRunAuditSummaryVO", description = "Agent运行和Token汇总")
public class AgentRunAuditSummaryVO {

    @Schema(description = "运行总数")
    private Long runCount;

    @Schema(description = "成功运行数")
    private Long successCount;

    @Schema(description = "失败运行数")
    private Long failedCount;

    @Schema(description = "取消运行数")
    private Long cancelledCount;

    @Schema(description = "中断运行数")
    private Long interruptedCount;

    @Schema(description = "运行中数量")
    private Long runningCount;

    @Schema(description = "输入Token总数")
    private Long inputTokens;

    @Schema(description = "输出Token总数")
    private Long outputTokens;

    @Schema(description = "总Token数")
    private Long totalTokens;

    @Schema(description = "平均运行耗时毫秒")
    private Long averageDurationMs;
}
