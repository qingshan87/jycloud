package com.jycloud.api.mcp.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.validator.constraints.Range;

/**
 * MCP API Key 查询 DTO
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "MCP API Key查询请求")
public class McpApiKeyQueryDTO extends QueryRequest {

    @Schema(description = "用户ID")
    @Positive(message = "用户ID必须为正数")
    private Long userId;

    @Range(min = -1, max = 1, message = "状态仅支持 -1、0 或 1")
    @Schema(description = "状态 1启用 0停用 -1已过期")
    private Integer status;

    @Size(max = 64, message = "密钥备注不能超过64个字符")
    @Schema(description = "密钥备注")
    private String keyName;
}
