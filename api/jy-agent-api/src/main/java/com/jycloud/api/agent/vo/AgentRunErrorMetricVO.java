package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 运行错误码分布。
 */
@Data
@Schema(name = "AgentRunErrorMetricVO", description = "运行错误码分布")
public class AgentRunErrorMetricVO {

    @Schema(description = "脱敏错误码")
    private String errorCode;

    @Schema(description = "脱敏错误摘要")
    private String errorMessage;

    @Schema(description = "发生次数")
    private Long runCount;
}
