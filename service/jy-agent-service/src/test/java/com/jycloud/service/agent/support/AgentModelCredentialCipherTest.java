package com.jycloud.service.agent.support;

import com.jycloud.service.agent.config.AgentModelProperties;
import com.jycloud.tool.common.exception.SysException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 模型凭证加密测试。
 */
class AgentModelCredentialCipherTest {

    private AgentModelCredentialCipher cipher;

    @BeforeEach
    void setUp() {
        AgentModelProperties properties = new AgentModelProperties();
        properties.setCredentialSecret("unit-test-model-credential-secret");
        cipher = new AgentModelCredentialCipher(properties);
    }

    @Test
    void shouldEncryptAndDecryptCredential() {
        String encrypted = cipher.encrypt("sk-test-secret", "10001", "qwen-prod");

        assertThat(encrypted).startsWith("v1:");
        assertThat(encrypted).doesNotContain("sk-test-secret");
        assertThat(cipher.decrypt(encrypted, "10001", "qwen-prod"))
                .isEqualTo("sk-test-secret");
    }

    @Test
    void shouldRejectCipherFromAnotherTenantContext() {
        String encrypted = cipher.encrypt("sk-test-secret", "10001", "qwen-prod");

        assertThatThrownBy(() -> cipher.decrypt(encrypted, "10002", "qwen-prod"))
                .isInstanceOf(SysException.class)
                .hasMessage("解密模型凭证失败，请检查加密密钥是否发生变更");
    }

    @Test
    void shouldReportMissingCredentialSecretClearly() {
        AgentModelProperties properties = new AgentModelProperties();
        properties.setCredentialSecret(" ");
        AgentModelCredentialCipher missingSecretCipher =
                new AgentModelCredentialCipher(properties);

        assertThatThrownBy(() ->
                missingSecretCipher.encrypt("sk-test-secret", "10001", "qwen-prod"))
                .isInstanceOf(SysException.class)
                .hasMessage("模型凭证加密密钥未配置，请设置 AGENT_MODEL_CREDENTIAL_SECRET");
    }
}
