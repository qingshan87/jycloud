package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.hibernate.validator.constraints.Range;

import java.util.List;

/**
 * Agent 授权对象新增或撤销请求。
 */
@Data
@Schema(description = "Agent授权对象新增或撤销请求")
public class AgentAccessGrantSaveDTO {

    @NotNull(message = "Agent ID不能为空")
    @Schema(description = "Agent定义ID")
    private Long agentId;

    @NotNull(message = "授权对象类型不能为空")
    @Range(min = 1, max = 3, message = "授权对象类型仅支持 1=用户 2=角色 3=部门")
    @Schema(description = "授权对象类型 1=用户 2=角色 3=部门")
    private Integer subjectType;

    @NotEmpty(message = "授权对象不能为空")
    @Size(max = 200, message = "单次最多处理200个授权对象")
    @Schema(description = "授权对象ID集合")
    private List<@NotNull(message = "授权对象ID不能为空") Long> subjectIds;
}
