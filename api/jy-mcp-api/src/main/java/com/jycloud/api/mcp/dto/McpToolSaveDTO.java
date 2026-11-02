package com.jycloud.api.mcp.dto;

import com.alibaba.fastjson2.annotation.JSONField;
import com.jycloud.api.mcp.entity.json.ParamField;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import com.jycloud.api.mcp.entity.json.UpstreamConfig;
import com.jycloud.api.mcp.support.StrictJsonFieldReader;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.hibernate.validator.constraints.Range;

import java.util.List;

/**
 * MCP 工具保存 DTO
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Data
@Schema(description = "MCP工具保存请求")
public class McpToolSaveDTO {

    @NotBlank(message = "工具编码不能为空")
    @Size(max = 64, message = "工具编码不能超过64个字符")
    @Pattern(regexp = "^[a-z][a-z0-9_]*$", message = "工具编码只允许小写字母、数字和下划线")
    @Schema(description = "工具编码，小写snake_case")
    private String toolCode;

    @NotBlank(message = "工具名称不能为空")
    @Size(max = 128, message = "工具名称不能超过128个字符")
    @Schema(description = "工具展示名")
    private String toolName;

    @NotBlank(message = "工具描述不能为空")
    @Size(max = 1024, message = "工具描述不能超过1024个字符")
    @Schema(description = "供LLM理解的工具描述")
    private String description;

    @NotBlank(message = "业务系统ID不能为空")
    @Size(max = 64, message = "业务系统ID不能超过64个字符")
    @Schema(description = "所属业务系统ID")
    private String clientId;

    @NotNull(message = "上游类型不能为空")
    @Range(min = 1, max = 2, message = "上游类型仅支持 1=内部服务、2=外部API")
    @Schema(description = "上游类型 1=内部服务 2=外部API")
    private Byte targetType;

    @Size(max = 128, message = "内部服务名不能超过128个字符")
    @Schema(description = "内部服务名")
    private String targetService;

    @Size(max = 512, message = "外部API基地址不能超过512个字符")
    @Schema(description = "外部API基地址")
    private String baseUrl;

    @NotBlank(message = "请求方法不能为空")
    @Schema(description = "上游请求方法")
    private String httpMethod;

    @NotBlank(message = "URL模板不能为空")
    @Size(max = 512, message = "URL模板不能超过512个字符")
    @Schema(description = "上游URL路径模板")
    private String urlTemplate;

    @Size(max = 8, message = "请求体类型不能超过8个字符")
    @Schema(description = "请求体类型 JSON/FORM")
    private String contentType;

    @NotNull(message = "鉴权类型不能为空")
    @Range(min = 0, max = 2, message = "鉴权类型仅支持 0、1、2")
    @Schema(description = "上游鉴权类型")
    private Byte authType;

    @JSONField(deserializeUsing = StrictJsonFieldReader.class)
    @Valid
    @Schema(description = "MCP入参字段树")
    private List<ParamField> paramFields;

    @JSONField(deserializeUsing = StrictJsonFieldReader.class)
    @Schema(description = "上游静态请求配置")
    private UpstreamConfig upstreamConfig;

    @JSONField(deserializeUsing = StrictJsonFieldReader.class)
    @Schema(description = "上游响应解析规则")
    private ResponseSpec responseSpec;

    @Range(min = 0, max = 1, message = "状态仅支持 0 或 1")
    @Schema(description = "状态 0禁用 1启用")
    private Byte status;
}
