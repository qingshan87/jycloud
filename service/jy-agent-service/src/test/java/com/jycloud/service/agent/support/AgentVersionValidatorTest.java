package com.jycloud.service.agent.support;

import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentModelParamsDTO;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.tool.common.exception.SysException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Agent 版本发布校验测试。
 */
class AgentVersionValidatorTest {

    @Test
    void shouldAcceptPublishedModelConfigAndAllowedModel() {
        AgentModelConfig config = publishedConfig();

        AgentVersionValidator.validateModelBinding(config, "deepseek-chat");
    }

    @Test
    void shouldRejectDraftModelConfig() {
        AgentModelConfig config = publishedConfig();
        config.setStatus(AgentConstant.MODEL_CONFIG_STATUS_DRAFT);

        assertThatThrownBy(() ->
                AgentVersionValidator.validateModelBinding(config, "deepseek-chat"))
                .isInstanceOf(SysException.class)
                .hasMessage("只能绑定已发布的模型配置");
    }

    @Test
    void shouldRejectExpiredCredentialAndModelOutsideWhitelist() {
        AgentModelConfig expired = publishedConfig();
        expired.setCredentialExpiresAt(LocalDateTime.now().minusSeconds(1));
        assertThatThrownBy(() ->
                AgentVersionValidator.validateModelBinding(expired, "deepseek-chat"))
                .hasMessageContaining("凭证已过期");

        assertThatThrownBy(() ->
                AgentVersionValidator.validateModelBinding(publishedConfig(), "unknown-model"))
                .isInstanceOf(SysException.class)
                .hasMessage("绑定的模型不在模型配置允许列表中");
    }

    @Test
    void shouldGenerateStableConfigHash() {
        AgentVersion version = new AgentVersion();
        version.setAgentNameSnapshot("销售助手");
        version.setModelConfigId(1001L);
        version.setModelName("deepseek-chat");
        AgentModelParamsDTO params = new AgentModelParamsDTO();
        params.setTemperature(new BigDecimal("0.7"));
        params.setMaxTokens(4096);
        params.setTopP(new BigDecimal("0.9"));
        version.setModelParams(params);
        version.setSystemPrompt("你是销售助手");

        String first = AgentVersionValidator.configHash(version);
        String second = AgentVersionValidator.configHash(version);

        assertThat(first).hasSize(64).isEqualTo(second);
    }

    private static AgentModelConfig publishedConfig() {
        AgentModelConfig config = new AgentModelConfig();
        config.setId(1001L);
        config.setStatus(AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED);
        config.setCredentialExpiresAt(LocalDateTime.now().plusDays(1));
        config.setAllowedModels(List.of("deepseek-chat", "deepseek-reasoner"));
        return config;
    }

}
