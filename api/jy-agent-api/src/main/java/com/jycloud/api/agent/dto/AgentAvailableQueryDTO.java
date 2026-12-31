package com.jycloud.api.agent.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 当前用户可用 Agent 分页查询。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "当前用户可用Agent分页查询")
public class AgentAvailableQueryDTO extends QueryRequest {

    @Schema(description = "Agent名称、编码或简介关键字")
    private String keyword;
}
