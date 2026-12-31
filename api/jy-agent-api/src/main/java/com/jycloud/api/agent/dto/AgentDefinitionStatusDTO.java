package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.hibernate.validator.constraints.Range;

/**
 * Agent 定义状态变更请求。
 */
@Data
@Schema(description = "Agent定义状态变更请求")
public class AgentDefinitionStatusDTO {

    @NotNull(message = "状态不能为空")
    @Range(min = 1, max = 2, message = "状态仅支持 1=启用、2=停用")
    @Schema(description = "目标状态 1=已发布 2=已停用")
    private Integer status;
}
