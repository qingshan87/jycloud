package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 运行趋势统计。
 */
@Data
@Schema(name = "AgentRunTrendMetricVO", description = "运行趋势统计")
public class AgentRunTrendMetricVO {

    @Schema(description = "时间桶")
    private String timeBucket;

    @Schema(description = "运行次数")
    private Long runCount;

    @Schema(description = "失败和中断次数")
    private Long failedCount;

    @Schema(description = "总Token数")
    private Long totalTokens;
}
