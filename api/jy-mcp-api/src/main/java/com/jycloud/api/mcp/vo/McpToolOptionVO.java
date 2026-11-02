package com.jycloud.api.mcp.vo;

import com.jycloud.api.mcp.entity.McpTool;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 角色工具授权使用的精简工具信息，不包含上游鉴权和静态请求头配置。
 */
@Data
@Schema(name = "McpToolOptionVO", description = "可分配MCP工具")
public class McpToolOptionVO {

    private Long id;
    private String toolCode;
    private String toolName;
    private String description;
    private String clientId;
    private String httpMethod;
    private Byte status;

    public static McpToolOptionVO from(McpTool entity) {
        if (entity == null) {
            return null;
        }
        McpToolOptionVO vo = new McpToolOptionVO();
        vo.setId(entity.getId());
        vo.setToolCode(entity.getToolCode());
        vo.setToolName(entity.getToolName());
        vo.setDescription(entity.getDescription());
        vo.setClientId(entity.getClientId());
        vo.setHttpMethod(entity.getHttpMethod());
        vo.setStatus(entity.getStatus());
        return vo;
    }
}
