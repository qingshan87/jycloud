package com.jycloud.service.agent.support;

import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentModelConfigSaveDTO;
import com.jycloud.tool.common.exception.SysException;
import org.apache.commons.lang3.StringUtils;

import java.net.URI;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * 模型接入配置业务校验。
 */
public final class AgentModelConfigValidator {

    private AgentModelConfigValidator() {
    }

    /**
     * 校验保存请求。
     *
     * @param dto 保存请求
     * @param creating 是否新建
     */
    public static void validateSave(AgentModelConfigSaveDTO dto, boolean creating) {
        if (dto == null) {
            throw new SysException("模型接入配置不能为空");
        }
        if (creating && StringUtils.isBlank(dto.getApiKey())) {
            throw new SysException("新增模型接入配置时 API Key 不能为空");
        }
        if (!AgentConstant.MODEL_PROTOCOL_OPENAI_COMPATIBLE.equals(dto.getProtocol())) {
            throw new SysException("当前仅支持 OpenAI 兼容模型协议");
        }
        validateBaseUrl(dto.getBaseUrl());
        validateModels(dto.getAllowedModels());
        if (dto.getCredentialExpiresAt() != null
                && !dto.getCredentialExpiresAt().isAfter(LocalDateTime.now())) {
            throw new SysException("凭证到期时间必须晚于当前时间");
        }
    }

    /**
     * 规范化模型服务地址并校验协议。
     *
     * @param baseUrl 服务地址
     * @return 去除尾部斜杠的地址
     */
    public static String normalizeBaseUrl(String baseUrl) {
        validateBaseUrl(baseUrl);
        return baseUrl.trim().replaceAll("/+$", "");
    }

    /**
     * 规范化允许模型列表，去重并保持输入顺序。
     *
     * @param models 模型列表
     * @return 不可变模型列表
     */
    public static List<String> normalizeModels(List<String> models) {
        validateModels(models);
        LinkedHashSet<String> values = new LinkedHashSet<>();
        models.stream()
                .map(String::trim)
                .forEach(values::add);
        return List.copyOf(new ArrayList<>(values));
    }

    private static void validateBaseUrl(String baseUrl) {
        if (StringUtils.isBlank(baseUrl)) {
            throw new SysException("模型服务地址不能为空");
        }
        try {
            URI uri = URI.create(baseUrl.trim());
            if (!"http".equalsIgnoreCase(uri.getScheme())
                    && !"https".equalsIgnoreCase(uri.getScheme())) {
                throw new IllegalArgumentException("unsupported scheme");
            }
            if (StringUtils.isBlank(uri.getHost())) {
                throw new IllegalArgumentException("missing host");
            }
        } catch (IllegalArgumentException e) {
            throw new SysException("模型服务地址必须是有效的 HTTP 或 HTTPS 地址");
        }
    }

    private static void validateModels(List<String> models) {
        if (models == null || models.isEmpty()) {
            throw new SysException("允许模型不能为空");
        }
        for (String model : models) {
            if (StringUtils.isBlank(model) || model.trim().length() > 128) {
                throw new SysException("模型名称不能为空且不能超过128个字符");
            }
        }
    }
}
