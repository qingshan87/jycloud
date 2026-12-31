package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.api.agent.entity.AgentModelConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 模型接入配置控制面返回对象。
 *
 * <p>不返回 API Key 明文或密文。
 */
@Data
@Schema(name = "AgentModelConfigVO", description = "模型接入配置")
public class AgentModelConfigVO {

    @Schema(description = "模型接入配置ID")
    private Long id;

    @Schema(description = "租户内稳定编码")
    private String configCode;

    @Schema(description = "配置名称")
    private String configName;

    @Schema(description = "配置说明")
    private String description;

    @Schema(description = "接入协议 1=OpenAI兼容")
    private Integer protocol;

    @Schema(description = "模型服务地址")
    private String baseUrl;

    @Schema(description = "允许绑定的模型名称列表")
    private List<String> allowedModels;

    @Schema(description = "状态 0=草稿 1=已发布 2=已停用")
    private Integer status;

    @Schema(description = "是否已配置API Key")
    private Boolean credentialConfigured;

    @Schema(description = "凭证到期时间，空表示未设置")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime credentialExpiresAt;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    @Schema(description = "创建人名称")
    private String createUserName;

    @Schema(description = "更新人名称")
    private String updateUserName;

    /**
     * 从实体转换，敏感凭证不进入返回对象。
     *
     * @param entity 模型接入实体
     * @return 脱敏返回对象
     */
    public static AgentModelConfigVO from(AgentModelConfig entity) {
        if (entity == null) {
            return null;
        }
        AgentModelConfigVO vo = new AgentModelConfigVO();
        vo.setId(entity.getId());
        vo.setConfigCode(entity.getConfigCode());
        vo.setConfigName(entity.getConfigName());
        vo.setDescription(entity.getDescription());
        vo.setProtocol(entity.getProtocol());
        vo.setBaseUrl(entity.getBaseUrl());
        vo.setAllowedModels(entity.getAllowedModels());
        vo.setStatus(entity.getStatus());
        vo.setCredentialConfigured(entity.getCredentialCipher() != null
                && !entity.getCredentialCipher().isBlank());
        vo.setCredentialExpiresAt(entity.getCredentialExpiresAt());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        vo.setCreateUserName(entity.getCreateUserName());
        vo.setUpdateUserName(entity.getUpdateUserName());
        return vo;
    }
}
