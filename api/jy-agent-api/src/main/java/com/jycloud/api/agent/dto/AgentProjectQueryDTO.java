package com.jycloud.api.agent.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 当前用户项目分页查询。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "当前用户项目分页查询")
public class AgentProjectQueryDTO extends QueryRequest {

    @Size(max = 100, message = "查询关键词不能超过100个字符")
    @Schema(description = "项目名称关键词")
    private String keyword;

    @Schema(description = "状态 0=停用 1=启用")
    private Integer status;
}
