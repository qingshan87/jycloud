package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户个人项目。
 */
@Data
@Schema(name = "AgentProjectVO", description = "用户个人项目")
public class AgentProjectVO {

    @Schema(description = "项目ID")
    private Long id;

    @Schema(description = "项目名称")
    private String projectName;

    @Schema(description = "项目说明")
    private String description;

    @Schema(description = "状态 0=停用 1=启用")
    private Integer status;

    @Schema(description = "有效上下文数量")
    private Long contextCount;

    @Schema(description = "项目会话总数")
    private Long sessionCount;

    @Schema(description = "进行中的项目会话数量")
    private Long runningSessionCount;

    @Schema(description = "最近一次项目会话活跃时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime lastMessageAt;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
}
