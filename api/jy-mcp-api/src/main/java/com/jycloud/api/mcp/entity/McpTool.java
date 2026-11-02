package com.jycloud.api.mcp.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.SqlCondition;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.Fastjson2TypeHandler;
import com.jycloud.api.mcp.entity.json.ParamField;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import com.jycloud.api.mcp.entity.json.UpstreamConfig;
import com.jycloud.tool.common.base.BaseEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * <p>
 * MCP 工具注册表
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName(value = "t_mcp_tool", autoResultMap = true)
@Schema(name = "McpTool", description = "MCP工具")
public class McpTool extends BaseEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "工具名，snake_case")
    @TableField(value = "tool_code", condition = SqlCondition.LIKE)
    private String toolCode;

    @Schema(description = "工具展示名")
    @TableField(value = "tool_name", condition = SqlCondition.LIKE)
    private String toolName;

    @Schema(description = "供LLM理解的工具描述")
    @TableField("description")
    private String description;

    @Schema(description = "所属业务系统ID")
    @TableField("client_id")
    private String clientId;

    @Schema(description = "上游类型 1=内部服务 2=外部API")
    @TableField("target_type")
    private Byte targetType;

    @Schema(description = "内部服务名")
    @TableField("target_service")
    private String targetService;

    @Schema(description = "外部API基地址")
    @TableField("base_url")
    private String baseUrl;

    @Schema(description = "上游请求方法")
    @TableField("http_method")
    private String httpMethod;

    @Schema(description = "上游URL路径模板")
    @TableField("url_template")
    private String urlTemplate;

    @Schema(description = "请求体类型 JSON/FORM")
    @TableField("content_type")
    private String contentType;

    @Schema(description = "上游鉴权类型")
    @TableField("auth_type")
    private Byte authType;

    @Schema(description = "MCP入参字段树")
    @TableField(value = "param_fields", typeHandler = Fastjson2TypeHandler.class)
    private List<ParamField> paramFields;

    @Schema(description = "上游静态请求配置")
    @TableField(value = "upstream_config", typeHandler = Fastjson2TypeHandler.class)
    private UpstreamConfig upstreamConfig;

    @Schema(description = "上游响应解析规则")
    @TableField(value = "response_spec", typeHandler = Fastjson2TypeHandler.class)
    private ResponseSpec responseSpec;

    @Schema(description = "状态 0禁用 1启用")
    @TableField("status")
    private Byte status;
}
