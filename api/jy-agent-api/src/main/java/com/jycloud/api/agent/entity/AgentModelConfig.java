package com.jycloud.api.agent.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.Fastjson2TypeHandler;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.tool.common.base.TenantEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 租户模型接入配置。
 *
 * <p>API Key 只保存密文，不进入接口返回和普通日志。
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName(value = "t_agent_model_config", autoResultMap = true)
@Schema(name = "AgentModelConfig", description = "租户模型接入配置")
public class AgentModelConfig extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "租户内稳定编码")
    @TableField("config_code")
    private String configCode;

    @Schema(description = "配置名称")
    @TableField("config_name")
    private String configName;

    @Schema(description = "配置说明")
    @TableField(value = "description", updateStrategy = FieldStrategy.ALWAYS)
    private String description;

    @Schema(description = "接入协议 1=OpenAI兼容")
    @TableField("protocol")
    private Integer protocol;

    @Schema(description = "模型服务地址")
    @TableField("base_url")
    private String baseUrl;

    @Schema(description = "加密API Key", hidden = true)
    @TableField("credential_cipher")
    private String credentialCipher;

    @Schema(description = "允许绑定的模型名称")
    @TableField(value = "allowed_models", typeHandler = Fastjson2TypeHandler.class)
    private List<String> allowedModels;

    @Schema(description = "状态 0=草稿 1=已发布 2=已停用")
    @TableField("status")
    private Integer status;

    @Schema(description = "凭证到期时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField(value = "credential_expires_at", updateStrategy = FieldStrategy.ALWAYS)
    private LocalDateTime credentialExpiresAt;

}
