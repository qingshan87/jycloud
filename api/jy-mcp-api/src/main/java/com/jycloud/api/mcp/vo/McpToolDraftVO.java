package com.jycloud.api.mcp.vo;

import com.jycloud.api.mcp.entity.json.ParamField;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import com.jycloud.api.mcp.entity.json.UpstreamConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 根据 OpenAPI 接口生成的 MCP 工具草稿。客户端必须允许人工修改后再保存。
 */
@Data
@Schema(name = "McpToolDraftVO", description = "MCP工具导入草稿")
public class McpToolDraftVO {

    private String toolCode;
    private String toolName;
    private String description;
    private String clientId;
    private Integer targetType;
    private String targetService;
    private String baseUrl;
    private String httpMethod;
    private String urlTemplate;
    private String contentType;
    private Integer authType;
    private List<ParamField> paramFields;
    private UpstreamConfig upstreamConfig;
    private ResponseSpec responseSpec;
    private Integer status;
    private List<String> warnings;
}
