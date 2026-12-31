package com.jycloud.api.agent.vo;

import com.alibaba.fastjson2.JSON;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jycloud.api.agent.dto.AgentModelConfigSaveDTO;
import com.jycloud.api.agent.entity.AgentModelConfig;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 模型凭证序列化安全测试。
 */
class AgentModelConfigSecretSerializationTest {

    private static final String API_KEY = "sk-secret-must-not-leak";
    private static final String CIPHER = "v1:cipher-must-not-leak";

    @Test
    void shouldExcludeApiKeyFromLogAndSerializationContracts() throws Exception {
        AgentModelConfigSaveDTO dto = new AgentModelConfigSaveDTO();
        dto.setApiKey(API_KEY);

        assertThat(dto.toString()).doesNotContain(API_KEY);
        assertThat(JSON.toJSONString(dto)).doesNotContain(API_KEY);
        assertThat(new ObjectMapper().writeValueAsString(dto)).doesNotContain(API_KEY);
    }

    @Test
    void shouldReturnOnlyCredentialPresenceFromEntity() throws Exception {
        AgentModelConfig entity = new AgentModelConfig();
        entity.setCredentialCipher(CIPHER);
        entity.setAllowedModels(List.of("qwen-max"));

        AgentModelConfigVO vo = AgentModelConfigVO.from(entity);
        String json = new ObjectMapper().writeValueAsString(vo);

        assertThat(vo.getCredentialConfigured()).isTrue();
        assertThat(json).doesNotContain("credentialCipher");
        assertThat(json).doesNotContain(CIPHER);
    }

    @Test
    void shouldAcceptApiKeyFromSpringJacksonRequest() throws Exception {
        String requestJson = """
                {
                  "configCode": "deepseek",
                  "configName": "DeepSeek",
                  "protocol": 1,
                  "baseUrl": "https://api.deepseek.com",
                  "apiKey": "sk-secret-must-not-leak",
                  "allowedModels": ["deepseek-chat"]
                }
                """;
        ObjectMapper mapper = new ObjectMapper();

        AgentModelConfigSaveDTO dto =
                mapper.readValue(requestJson, AgentModelConfigSaveDTO.class);
        String serialized = mapper.writeValueAsString(dto);

        assertThat(dto.getApiKey()).isEqualTo(API_KEY);
        assertThat(serialized).doesNotContain(API_KEY);
    }
}
