package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.math.BigDecimal;

/**
 * Agent 模型生成参数。
 */
@Data
@Schema(description = "Agent模型生成参数")
public class AgentModelParamsDTO {

    @DecimalMin(value = "0.0", message = "temperature不能小于0")
    @DecimalMax(value = "2.0", message = "temperature不能大于2")
    @Schema(description = "随机性，范围0-2")
    private BigDecimal temperature;

    @Min(value = 1, message = "maxTokens不能小于1")
    @Max(value = 200000, message = "maxTokens不能大于200000")
    @Schema(description = "单次最大输出Token")
    private Integer maxTokens;

    @DecimalMin(value = "0.0", message = "topP不能小于0")
    @DecimalMax(value = "1.0", message = "topP不能大于1")
    @Schema(description = "核采样阈值，范围0-1")
    private BigDecimal topP;
}
