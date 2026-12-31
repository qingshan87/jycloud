package com.jycloud.api.agent.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * Agent 运行审计查询条件。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "Agent运行审计查询条件")
public class AgentRunAuditQueryDTO extends QueryRequest {

    @Size(max = 100, message = "查询关键词不能超过100个字符")
    @Schema(description = "请求ID、回复ID、Agent、模型配置或模型名称关键词")
    private String keyword;

    @Min(value = 0, message = "运行状态不正确")
    @Max(value = 4, message = "运行状态不正确")
    @Schema(description = "运行状态 0=运行中 1=成功 2=失败 3=取消 4=中断")
    private Integer status;

    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "模型接入配置ID")
    private Long modelConfigId;

    @Schema(description = "会话ID")
    private Long sessionId;

    @Schema(description = "用户ID")
    private Long userId;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "结束时间")
    private LocalDateTime endTime;

    @Schema(description = "趋势粒度 hour=按小时 day=按天", hidden = true)
    private String granularity;
}
