package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Agent 管理员当前可绑定的 MCP 工具。
 */
@Data
@Schema(name = "AgentToolOptionVO", description = "Agent可绑定工具")
public class AgentToolOptionVO {

    @Schema(description = "MCP工具ID")
    private Long id;

    @Schema(description = "工具编码")
    private String toolCode;

    @Schema(description = "工具名称")
    private String toolName;

    @Schema(description = "工具说明")
    private String description;

    @Schema(description = "所属业务系统ID")
    private String clientId;

    @Schema(description = "上游请求方法")
    private String httpMethod;
}
