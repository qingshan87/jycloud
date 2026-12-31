package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 当前用户可使用的 Agent。
 */
@Data
@Schema(name = "AgentAvailableVO", description = "用户可用Agent")
public class AgentAvailableVO {

    @Schema(description = "Agent定义ID")
    private Long id;

    @Schema(description = "Agent编码")
    private String agentCode;

    @Schema(description = "Agent名称")
    private String agentName;

    @Schema(description = "Agent简介")
    private String description;

    @Schema(description = "图标")
    private String icon;

    @Schema(description = "当前发布版本ID")
    private Long agentVersionId;

    @Schema(description = "当前发布版本号")
    private Integer versionNo;

    @Schema(description = "模型名称")
    private String modelName;

    @Schema(description = "当前是否可创建会话")
    private Boolean available;

    @Schema(description = "不可用原因")
    private String unavailableReason;
}
