package com.jycloud.api.agent.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * Agent 定义分页查询请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Agent定义分页查询请求")
public class AgentDefinitionQueryDTO extends QueryRequest {

    @Schema(description = "Agent编码、名称或简介关键字")
    private String keyword;

    @Schema(description = "状态 0=草稿 1=已发布 2=已停用")
    private Integer status;

    @Schema(description = "使用范围 1=指定授权 2=租户公开")
    private Integer accessMode;
}
