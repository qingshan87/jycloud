package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * Agent 运行审计详情。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(name = "AgentRunAuditDetailVO", description = "Agent运行审计详情")
public class AgentRunAuditDetailVO extends AgentRunAuditPageVO {

    @Schema(description = "工具调用轨迹")
    private List<AgentToolCallVO> toolCalls;
}
