package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建普通 Agent 会话请求。
 */
@Data
@Schema(description = "创建普通Agent会话请求")
public class AgentSessionCreateDTO {

    @NotNull(message = "Agent ID不能为空")
    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "项目ID；为空表示普通会话")
    private Long projectId;
}
