package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 项目上下文提议确认请求。
 */
@Data
@Schema(description = "项目上下文提议确认请求")
public class AgentProjectContextConfirmDTO {

    @NotNull(message = "确认结果不能为空")
    @Schema(description = "是否同意保存")
    private Boolean approved;
}
