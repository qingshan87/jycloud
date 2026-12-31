package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 工具调用人工确认请求。
 */
@Data
@Schema(description = "工具调用人工确认请求")
public class AgentApprovalDTO {

    @NotNull(message = "确认结果不能为空")
    @Min(value = 1, message = "确认结果不正确")
    @Max(value = 2, message = "确认结果不正确")
    @Schema(description = "确认结果 1=批准 2=拒绝")
    private Integer decision;

    @Size(max = 512, message = "确认备注不能超过512个字符")
    @Schema(description = "确认备注")
    private String comment;
}
