package com.jycloud.api.mcp.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 内部服务 OpenAPI 接口摘要，用于选择要导入为 MCP 工具的接口。
 */
@Data
@Schema(name = "McpServiceOperationVO", description = "内部服务接口摘要")
public class McpServiceOperationVO {

    private String serviceName;
    private String httpMethod;
    private String path;
    private String operationId;
    private String summary;
    private String description;
    private List<String> tags;
    private boolean deprecated;
}
