package com.jycloud.api.mcp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.experimental.Accessors;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * MCP 工具调用审计，纯追加表
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Data
@EqualsAndHashCode(callSuper = false)
@Accessors(chain = true)
@TableName("t_mcp_call_log")
@Schema(name = "McpCallLog", description = "MCP工具调用审计")
public class McpCallLog implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "链路请求ID")
    @TableField("request_id")
    private String requestId;

    @Schema(description = "调用者用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "调用者名称快照")
    @TableField("user_name")
    private String userName;

    @Schema(description = "租户ID")
    @TableField("tenant_id")
    private String tenantId;

    @Schema(description = "工具ID快照")
    @TableField("tool_id")
    private Long toolId;

    @Schema(description = "工具编码快照")
    @TableField("tool_code")
    private String toolCode;

    @Schema(description = "工具名称快照")
    @TableField("tool_name")
    private String toolName;

    @Schema(description = "API Key ID")
    @TableField("api_key_id")
    private Long apiKeyId;

    @Schema(description = "MCP客户端标识")
    @TableField("client_name")
    private String clientName;

    @Schema(description = "原始User-Agent")
    @TableField("user_agent")
    private String userAgent;

    @Schema(description = "脱敏后的参数摘要")
    @TableField("args_summary")
    private String argsSummary;

    @Schema(description = "授权决策 allow/deny")
    @TableField("decision")
    private String decision;

    @Schema(description = "拒绝原因")
    @TableField("deny_reason")
    private String denyReason;

    @Schema(description = "上游HTTP状态码")
    @TableField("http_status")
    private Integer httpStatus;

    @Schema(description = "执行失败错误码")
    @TableField("error_code")
    private String errorCode;

    @Schema(description = "脱敏后的失败信息")
    @TableField("error_message")
    private String errorMessage;

    @Schema(description = "脱敏、截断后的返回摘要")
    @TableField("response_summary")
    private String responseSummary;

    @Schema(description = "返回内容字节数")
    @TableField("response_size_bytes")
    private Long responseSizeBytes;

    @Schema(description = "返回内容SHA-256摘要")
    @TableField("response_hash")
    private String responseHash;

    @Schema(description = "调用耗时（毫秒）")
    @TableField("duration_ms")
    private Integer durationMs;

    @Schema(description = "发生时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("create_time")
    private LocalDateTime createTime;
}
