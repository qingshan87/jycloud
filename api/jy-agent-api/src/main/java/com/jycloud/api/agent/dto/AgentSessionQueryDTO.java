package com.jycloud.api.agent.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 当前用户会话分页查询。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "当前用户会话分页查询")
public class AgentSessionQueryDTO extends QueryRequest {

    @Size(max = 100, message = "查询关键词不能超过100个字符")
    @Schema(description = "会话标题关键词")
    private String keyword;

    @Schema(description = "会话状态 0=进行中 1=已结束 2=已归档")
    private Integer status;

    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "项目ID")
    private Long projectId;

    @Schema(description = "会话范围 1=项目会话 2=普通会话；为空表示全部")
    private Integer sessionScope;
}
