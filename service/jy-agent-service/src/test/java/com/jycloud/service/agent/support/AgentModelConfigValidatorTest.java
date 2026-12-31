package com.jycloud.service.agent.support;

import com.jycloud.tool.common.exception.SysException;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 模型接入配置校验测试。
 */
class AgentModelConfigValidatorTest {

    @Test
    void shouldNormalizeBaseUrlAndModels() {
        assertThat(AgentModelConfigValidator.normalizeBaseUrl("https://model.example.com/v1/"))
                .isEqualTo("https://model.example.com/v1");
        assertThat(AgentModelConfigValidator.normalizeModels(
                        List.of(" qwen-max ", "qwen-plus", "qwen-max")))
                .containsExactly("qwen-max", "qwen-plus");
    }

    @Test
    void shouldRejectUnsupportedBaseUrlScheme() {
        assertThatThrownBy(() ->
                AgentModelConfigValidator.normalizeBaseUrl("ftp://model.example.com/v1"))
                .isInstanceOf(SysException.class)
                .hasMessage("模型服务地址必须是有效的 HTTP 或 HTTPS 地址");
    }

    @Test
    void shouldRejectBlankModelName() {
        assertThatThrownBy(() ->
                AgentModelConfigValidator.normalizeModels(List.of("qwen-max", " ")))
                .isInstanceOf(SysException.class)
                .hasMessage("模型名称不能为空且不能超过128个字符");
    }
}
