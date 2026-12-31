package com.jycloud.api.agent.vo;

import com.jycloud.api.agent.entity.AgentVersionTool;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * Agent 版本工具绑定返回对象。
 */
@Data
@Schema(name = "AgentVersionToolVO", description = "Agent版本工具绑定")
public class AgentVersionToolVO {

    @Schema(description = "绑定记录ID")
    private Long id;

    @Schema(description = "Agent版本ID")
    private Long agentVersionId;

    @Schema(description = "工具来源 1=MCP 2=内置")
    private Integer toolSource;

    @Schema(description = "MCP工具ID")
    private Long toolId;

    @Schema(description = "工具编码快照")
    private String toolCode;

    @Schema(description = "工具名称快照")
    private String toolName;

    @Schema(description = "执行方式 1=自动执行 2=执行前确认")
    private Integer executionMode;

    /**
     * 从实体转换。
     *
     * @param entity 绑定实体
     * @return 返回对象
     */
    public static AgentVersionToolVO from(AgentVersionTool entity) {
        if (entity == null) {
            return null;
        }
        AgentVersionToolVO vo = new AgentVersionToolVO();
        vo.setId(entity.getId());
        vo.setAgentVersionId(entity.getAgentVersionId());
        vo.setToolSource(entity.getToolSource());
        vo.setToolId(entity.getToolId());
        vo.setToolCode(entity.getToolCode());
        vo.setToolName(entity.getToolName());
        vo.setExecutionMode(entity.getExecutionMode());
        return vo;
    }
}
