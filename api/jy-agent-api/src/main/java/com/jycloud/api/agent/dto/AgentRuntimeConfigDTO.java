package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Agent 运行时资源限制。
 */
@Data
@Schema(description = "Agent运行时资源限制")
public class AgentRuntimeConfigDTO {

    @NotNull(message = "最大执行步数不能为空")
    @Min(value = 1, message = "最大执行步数不能小于1")
    @Max(value = 50, message = "最大执行步数不能大于50")
    @Schema(description = "单次运行最大模型迭代次数")
    private Integer maxIterations = 10;

    @NotNull(message = "运行超时时间不能为空")
    @Min(value = 10, message = "运行超时时间不能小于10秒")
    @Max(value = 600, message = "运行超时时间不能大于600秒")
    @Schema(description = "单次运行超时时间，单位秒")
    private Integer timeoutSeconds = 120;

    @NotNull(message = "最大工具调用数不能为空")
    @Min(value = 0, message = "最大工具调用数不能小于0")
    @Max(value = 50, message = "最大工具调用数不能大于50")
    @Schema(description = "单次运行最大工具调用数")
    private Integer maxToolCalls = 10;
}
