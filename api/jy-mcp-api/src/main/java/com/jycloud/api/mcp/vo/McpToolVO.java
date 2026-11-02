package com.jycloud.api.mcp.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.api.mcp.entity.json.ParamField;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import com.jycloud.api.mcp.entity.json.UpstreamConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * MCP 工具控制面返回对象，避免直接暴露持久化实体。
 */
@Data
@Schema(name = "McpToolVO", description = "MCP工具")
public class McpToolVO {

    private Long id;
    private String toolCode;
    private String toolName;
    private String description;
    private String clientId;
    private Byte targetType;
    private String targetService;
    private String baseUrl;
    private String httpMethod;
    private String urlTemplate;
    private String contentType;
    private Byte authType;
    private List<ParamField> paramFields;
    private UpstreamConfig upstreamConfig;
    private ResponseSpec responseSpec;
    private Byte status;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;
    private String createUserName;
    private String updateUserName;

    public static McpToolVO from(McpTool entity) {
        if (entity == null) {
            return null;
        }
        McpToolVO vo = new McpToolVO();
        vo.setId(entity.getId());
        vo.setToolCode(entity.getToolCode());
        vo.setToolName(entity.getToolName());
        vo.setDescription(entity.getDescription());
        vo.setClientId(entity.getClientId());
        vo.setTargetType(entity.getTargetType());
        vo.setTargetService(entity.getTargetService());
        vo.setBaseUrl(entity.getBaseUrl());
        vo.setHttpMethod(entity.getHttpMethod());
        vo.setUrlTemplate(entity.getUrlTemplate());
        vo.setContentType(entity.getContentType());
        vo.setAuthType(entity.getAuthType());
        vo.setParamFields(entity.getParamFields());
        vo.setUpstreamConfig(entity.getUpstreamConfig());
        vo.setResponseSpec(entity.getResponseSpec());
        vo.setStatus(entity.getStatus());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        vo.setCreateUserName(entity.getCreateUserName());
        vo.setUpdateUserName(entity.getUpdateUserName());
        return vo;
    }
}
