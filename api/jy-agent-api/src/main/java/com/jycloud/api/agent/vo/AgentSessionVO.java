package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 当前用户的 Agent 会话信息。
 */
@Data
@Schema(name = "AgentSessionVO", description = "Agent会话")
public class AgentSessionVO {

    @Schema(description = "会话ID")
    private Long id;

    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "固化的Agent版本ID")
    private Long agentVersionId;

    @Schema(description = "Agent名称快照")
    private String agentName;

    @Schema(description = "Agent图标快照")
    private String agentIcon;

    @Schema(description = "Agent版本号")
    private Integer versionNo;

    @Schema(description = "模型名称")
    private String modelName;

    @Schema(description = "会话标题")
    private String title;

    @Schema(description = "状态 0=进行中 1=已结束 2=已归档")
    private Integer status;

    @Schema(description = "项目ID，普通会话为空")
    private Long projectId;

    @Schema(description = "项目名称，普通会话为空")
    private String projectName;

    @Schema(description = "欢迎语")
    private String welcomeMessage;

    @Schema(description = "推荐问题")
    private List<String> suggestedPrompts;

    @Schema(description = "当前会话固定版本绑定的工具")
    private List<AgentVersionToolVO> tools;

    @Schema(description = "最近消息时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime lastMessageAt;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
