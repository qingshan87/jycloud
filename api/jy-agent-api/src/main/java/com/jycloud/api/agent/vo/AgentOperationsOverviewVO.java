package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 智能体运营概览。
 */
@Data
@Schema(name = "AgentOperationsOverviewVO", description = "智能体运营概览")
public class AgentOperationsOverviewVO {

    @Schema(description = "核心指标")
    private AgentOperationsSummaryVO summary;

    @Schema(description = "使用趋势")
    private List<AgentOperationsTrendVO> trends;

    @Schema(description = "Agent使用排行")
    private List<AgentOperationsAgentMetricVO> agents;

    @Schema(description = "模型使用排行")
    private List<AgentOperationsModelMetricVO> models;

    @Schema(description = "工具调用排行")
    private List<AgentToolAuditMetricVO> tools;
}
