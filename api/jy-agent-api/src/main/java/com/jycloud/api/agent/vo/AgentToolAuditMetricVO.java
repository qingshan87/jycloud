package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 工具调用维度审计统计。
 */
@Data
@Schema(name = "AgentToolAuditMetricVO", description = "工具调用维度审计统计")
public class AgentToolAuditMetricVO {

    @Schema(description = "工具来源 1=MCP 2=内置")
    private Integer toolSource;

    @Schema(description = "工具编码")
    private String toolCode;

    @Schema(description = "工具名称")
    private String toolName;

    @Schema(description = "调用次数")
    private Long callCount;

    @Schema(description = "异常调用次数")
    private Long failedCount;

    @Schema(description = "平均执行耗时毫秒")
    private Long averageDurationMs;
}
