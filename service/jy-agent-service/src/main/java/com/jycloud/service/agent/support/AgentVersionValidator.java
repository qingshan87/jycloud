package com.jycloud.service.agent.support;

import com.alibaba.fastjson2.JSON;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.tool.common.exception.SysException;
import org.apache.commons.lang3.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Agent 版本发布前校验与配置摘要。
 */
public final class AgentVersionValidator {

    private AgentVersionValidator() {
    }

    /**
     * 校验模型配置和绑定模型当前可发布。
     *
     * @param config 模型接入配置
     * @param modelName 绑定的具体模型
     */
    public static void validateModelBinding(AgentModelConfig config, String modelName) {
        if (config == null) {
            throw new SysException("绑定的模型配置不存在");
        }
        if (!AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED.equals(config.getStatus())) {
            throw new SysException("只能绑定已发布的模型配置");
        }
        if (config.getCredentialExpiresAt() != null
                && !config.getCredentialExpiresAt().isAfter(LocalDateTime.now())) {
            throw new SysException("模型配置凭证已过期，不能保存或发布 Agent 版本");
        }
        String normalizedModel = StringUtils.trimToNull(modelName);
        if (normalizedModel == null) {
            throw new SysException("绑定的模型名称不能为空");
        }
        List<String> allowedModels = config.getAllowedModels();
        if (allowedModels == null || !allowedModels.contains(normalizedModel)) {
            throw new SysException("绑定的模型不在模型配置允许列表中");
        }
    }

    /**
     * 计算版本核心配置摘要，不包含发布人和发布时间。
     *
     * @param version Agent版本
     * @return SHA-256十六进制摘要
     */
    public static String configHash(AgentVersion version) {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("agentName", version.getAgentNameSnapshot());
        config.put("description", version.getDescriptionSnapshot());
        config.put("icon", version.getIconSnapshot());
        config.put("modelConfigId", version.getModelConfigId());
        config.put("modelName", version.getModelName());
        config.put("modelParams", version.getModelParams());
        config.put("systemPrompt", version.getSystemPrompt());
        config.put("welcomeMessage", version.getWelcomeMessage());
        config.put("suggestedPrompts", version.getSuggestedPrompts());
        config.put("runtimeConfig", version.getRuntimeConfig());
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(JSON.toJSONString(config).getBytes(StandardCharsets.UTF_8));
            return java.util.HexFormat.of().formatHex(digest);
        } catch (Exception e) {
            throw new SysException("计算Agent版本配置摘要失败");
        }
    }
}
