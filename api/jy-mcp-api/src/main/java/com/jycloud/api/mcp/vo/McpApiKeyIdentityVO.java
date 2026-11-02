package com.jycloud.api.mcp.vo;

import com.baomidou.mybatisplus.annotation.TableField;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * API Key 校验通过后返回给网关的身份信息。
 */
@Data
@Schema(name = "McpApiKeyIdentityVO", description = "MCP API Key 身份信息")
public class McpApiKeyIdentityVO {

    @Schema(description = "API Key 主键")
    private Long id;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "用于生成平台临时 JWT 的用户名")
    private String userName;

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "状态 1=启用 0=停用 -1=已过期")
    private Integer status;

    @Schema(description = "过期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime expiresAt;
}
