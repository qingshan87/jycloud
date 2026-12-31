package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * Agent 运行监控概览。
 */
@Data
@Schema(name = "AgentRunAuditOverviewVO", description = "Agent运行监控概览")
public class AgentRunAuditOverviewVO {

    @Schema(description = "运行和Token汇总")
    private AgentRunAuditSummaryVO summary;

    @Schema(description = "错误码分布")
    private List<AgentRunErrorMetricVO> errors;

    @Schema(description = "Agent运行统计")
    private List<AgentRunAgentMetricVO> agents;

    @Schema(description = "模型运行统计")
    private List<AgentRunModelMetricVO> models;

    @Schema(description = "工具调用统计")
    private List<AgentToolAuditMetricVO> tools;

    @Schema(description = "运行趋势")
    private List<AgentRunTrendMetricVO> trends;
}
