package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 模型维度运行统计。
 */
@Data
@Schema(name = "AgentRunModelMetricVO", description = "模型维度运行统计")
public class AgentRunModelMetricVO {

    @Schema(description = "模型接入配置ID")
    private Long modelConfigId;

    @Schema(description = "模型接入配置名称")
    private String modelConfigName;

    @Schema(description = "模型名称")
    private String modelName;

    @Schema(description = "运行次数")
    private Long runCount;

    @Schema(description = "失败和中断次数")
    private Long failedCount;

    @Schema(description = "总Token数")
    private Long totalTokens;

    @Schema(description = "平均运行耗时毫秒")
    private Long averageDurationMs;
}
