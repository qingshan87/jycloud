package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 等待人工确认的工具调用。
 */
@Data
@Schema(name = "AgentApprovalToolVO", description = "等待人工确认的工具调用")
public class AgentApprovalToolVO {

    @Schema(description = "AgentScope toolCallId")
    private String toolCallId;

    @Schema(description = "工具名称")
    private String toolName;

    @Schema(description = "脱敏参数摘要")
    private String argsSummary;
}
