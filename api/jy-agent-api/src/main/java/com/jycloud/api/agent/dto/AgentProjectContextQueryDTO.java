package com.jycloud.api.agent.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 项目上下文分页查询。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "项目上下文分页查询")
public class AgentProjectContextQueryDTO extends QueryRequest {

    @Size(max = 100, message = "查询关键词不能超过100个字符")
    @Schema(description = "标题或内容关键词")
    private String keyword;

    @Schema(description = "类型 1=事实 2=偏好 3=任务摘要 4=产物 5=引用")
    private Integer contextType;

    @Schema(description = "状态 0=停用 1=有效 2=待确认")
    private Integer status;
}
