package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 发送 Agent 会话消息请求。
 */
@Data
@Schema(description = "发送Agent会话消息请求")
public class AgentChatMessageDTO {

    @NotBlank(message = "消息内容不能为空")
    @Size(max = 8000, message = "单条消息不能超过8000个字符")
    @Schema(description = "用户消息内容")
    private String message;
}
