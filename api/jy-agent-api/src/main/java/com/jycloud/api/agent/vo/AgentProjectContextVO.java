package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户个人项目上下文。
 */
@Data
@Schema(name = "AgentProjectContextVO", description = "用户个人项目上下文")
public class AgentProjectContextVO {

    @Schema(description = "上下文ID")
    private Long id;

    @Schema(description = "项目ID")
    private Long projectId;

    @Schema(description = "类型 1=事实 2=偏好 3=任务摘要 4=产物 5=引用")
    private Integer contextType;

    @Schema(description = "上下文标题")
    private String title;

    @Schema(description = "上下文内容")
    private String content;

    @Schema(description = "来源AgentID")
    private Long sourceAgentId;

    @Schema(description = "来源会话ID")
    private Long sourceSessionId;

    @Schema(description = "来源消息ID")
    private Long sourceMessageId;

    @Schema(description = "状态 0=停用 1=有效 2=待确认")
    private Integer status;

    @Schema(description = "过期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime expiresAt;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}
