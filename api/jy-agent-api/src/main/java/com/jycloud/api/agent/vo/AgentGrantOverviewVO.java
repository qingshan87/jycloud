package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * Agent 当前可见范围与授权清单。
 */
@Data
@Schema(name = "AgentGrantOverviewVO", description = "Agent授权清单")
public class AgentGrantOverviewVO {

    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "使用范围 1=指定授权 2=租户内公开")
    private Integer accessMode;

    @Schema(description = "授权对象列表")
    private List<AgentAccessGrantVO> grants;
}
