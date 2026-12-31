package com.jycloud.service.agent.support;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工具调用审计摘要测试。
 */
class AgentToolCallSummarySupportTest {

    @Test
    void shouldMaskSensitiveArgumentsAndKeepBusinessParameters() {
        String summary = AgentToolCallSummarySupport.summarizeArguments("""
                {
                  "id": 1,
                  "keyword": "admin",
                  "token": "secret-token",
                  "phone": "13800000000"
                }
                """);

        assertThat(summary)
                .contains("\"id\":1")
                .contains("\"keyword\":\"admin\"")
                .contains("\"token\":\"[REDACTED]\"")
                .contains("\"phone\":\"[REDACTED]\"");
    }

    @Test
    void shouldTruncateLongToolResultAndHashArguments() {
        String result = AgentToolCallSummarySupport.summarizeResult("x".repeat(3000));

        assertThat(result).hasSizeLessThan(2048).contains("(truncated,total=3000)");
        assertThat(AgentToolCallSummarySupport.sha256("{\"id\":1}"))
                .isEqualTo("037c9214eef74cc3887f3a4f085b4e17d76280dafd273b0ee160c09c4ba1cfd4");
    }
}
