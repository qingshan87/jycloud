package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 引用指定模型接入配置的 Agent 版本。
 *
 * <p>用于模型配置修改或停用前的影响提示。一条记录对应一个 Agent 版本，
 * 同一 Agent 存在多个引用版本时返回多条记录。
 */
@Data
@Schema(name = "AgentModelConfigAffectedAgentVO", description = "受影响Agent版本")
public class AgentModelConfigAffectedAgentVO {

    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "Agent编码")
    private String agentCode;

    @Schema(description = "Agent名称")
    private String agentName;

    @Schema(description = "Agent版本ID")
    private Long agentVersionId;

    @Schema(description = "Agent版本号")
    private Integer versionNo;

    @Schema(description = "版本状态 0=草稿 1=当前发布 2=历史发布")
    private Integer versionStatus;
}
