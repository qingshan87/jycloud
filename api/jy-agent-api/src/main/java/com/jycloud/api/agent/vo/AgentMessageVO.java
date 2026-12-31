package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Agent 会话最终消息。
 */
@Data
@Schema(name = "AgentMessageVO", description = "Agent会话消息")
public class AgentMessageVO {

    @Schema(description = "消息ID")
    private Long id;

    @Schema(description = "运行ID")
    private Long runId;

    @Schema(description = "AgentScope回复ID")
    private String agentReplyId;

    @Schema(description = "会话内顺序号")
    private Integer sequenceNo;

    @Schema(description = "消息角色 1=用户 2=助手")
    private Integer messageRole;

    @Schema(description = "内容格式 1=文本 2=Markdown 3=JSON")
    private Integer contentFormat;

    @Schema(description = "消息内容")
    private String content;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
