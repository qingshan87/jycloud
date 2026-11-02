package com.jycloud.api.mcp.entity;

import com.alibaba.fastjson2.annotation.JSONField;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.SqlCondition;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.jycloud.tool.common.base.TenantEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/**
 * <p>
 * MCP 用户 API Key
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("t_mcp_user_api_key")
@Schema(name = "McpUserApiKey", description = "MCP用户API Key")
public class McpUserApiKey extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "用户ID")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "SHA-256密钥摘要", hidden = true)
    @JsonIgnore
    @JSONField(serialize = false)
    @TableField("key_hash")
    private String keyHash;

    @Schema(description = "AES-256-GCM密钥密文", hidden = true)
    @JsonIgnore
    @JSONField(serialize = false)
    @TableField("key_cipher")
    private String keyCipher;

    @Schema(description = "密钥备注")
    @TableField(value = "key_name", condition = SqlCondition.LIKE)
    private String keyName;

    @Schema(description = "过期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("expires_at")
    private LocalDateTime expiresAt;

    @Schema(description = "状态 1启用 0停用 -1已过期")
    @TableField("status")
    private Integer status;

    @Schema(description = "最近使用时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("last_used_at")
    private LocalDateTime lastUsedAt;

    @TableField(exist = false)
    @Schema(description = "用户真实姓名")
    private String realname;

    @TableField(exist = false)
    @Schema(description = "用户名")
    private String username;


    public static final String ID = "id";
}
