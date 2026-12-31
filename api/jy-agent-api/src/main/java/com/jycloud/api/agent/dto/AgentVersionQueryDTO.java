package com.jycloud.api.agent.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Agent 版本分页查询请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Agent版本分页查询请求")
public class AgentVersionQueryDTO extends QueryRequest {

    @NotNull(message = "Agent ID不能为空")
    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "版本状态 0=草稿 1=当前发布 2=历史发布")
    private Integer status;
}
