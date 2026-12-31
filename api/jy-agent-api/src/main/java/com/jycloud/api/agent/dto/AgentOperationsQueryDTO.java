package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 智能体运营概览查询。
 */
@Data
@Schema(description = "智能体运营概览查询")
public class AgentOperationsQueryDTO {

    @Min(value = 1, message = "统计天数不能小于1")
    @Max(value = 365, message = "统计天数不能超过365")
    @Schema(description = "统计最近天数 7=近7天 30=近30天 90=近90天")
    private Integer days = 7;

    @Schema(description = "统计开始时间，由服务端计算", hidden = true)
    private LocalDateTime startTime;

    @Schema(description = "统计结束时间，由服务端计算", hidden = true)
    private LocalDateTime endTime;

    @Schema(description = "趋势粒度 hour=按小时 day=按天", hidden = true)
    private String granularity;
}
