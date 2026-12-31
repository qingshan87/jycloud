package com.jycloud.api.agent.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 模型接入配置分页查询请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "模型接入配置分页查询请求")
public class AgentModelConfigQueryDTO extends QueryRequest {

    @Schema(description = "配置编码、名称或说明关键字")
    private String keyword;

    @Schema(description = "状态 0=草稿 1=已发布 2=已停用")
    private Integer status;
}
