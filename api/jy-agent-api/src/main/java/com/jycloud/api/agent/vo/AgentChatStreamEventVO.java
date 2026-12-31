package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Agent 会话 SSE 事件。
 */
@Data
@Schema(name = "AgentChatStreamEventVO", description = "Agent会话SSE事件")
public class AgentChatStreamEventVO {

    @Schema(description = "事件类型")
    private String type;

    @Schema(description = "会话ID")
    private Long sessionId;

    @Schema(description = "运行ID")
    private Long runId;

    @Schema(description = "AgentScope回复ID")
    private String replyId;

    @Schema(description = "文本增量")
    private String delta;

    @Schema(description = "工具调用ID")
    private String toolCallId;

    @Schema(description = "工具名称")
    private String toolName;

    @Schema(description = "工具执行状态")
    private String toolState;

    @Schema(description = "人工确认过期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime approvalExpiresAt;

    @Schema(description = "等待确认的工具调用")
    private List<AgentApprovalToolVO> approvalTools;

    @Schema(description = "事件摘要或错误提示")
    private String message;

    public static AgentChatStreamEventVO of(String type, Long sessionId, Long runId, String message) {
        AgentChatStreamEventVO event = new AgentChatStreamEventVO();
        event.setType(type);
        event.setSessionId(sessionId);
        event.setRunId(runId);
        event.setMessage(message);
        return event;
    }
}
