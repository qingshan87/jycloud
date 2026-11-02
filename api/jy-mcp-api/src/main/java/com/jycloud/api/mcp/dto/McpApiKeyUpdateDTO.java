package com.jycloud.api.mcp.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.hibernate.validator.constraints.Range;

@Data
@Schema(description = "MCP API Key修改请求")
public class McpApiKeyUpdateDTO {

    @Size(max = 64, message = "{noMoreThan}")
    @Schema(description = "密钥备注，长度 ≤ 64；null 表示不修改")
    private String keyName;

    @Range(min = 0, max = 1, message = "{range.number}")
    @Schema(description = "状态 1=启用 0=停用；null 表示不修改")
    private Integer status;
}
