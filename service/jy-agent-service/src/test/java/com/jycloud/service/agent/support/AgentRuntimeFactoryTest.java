package com.jycloud.service.agent.support;

import com.jycloud.api.agent.dto.AgentModelParamsDTO;
import com.jycloud.api.agent.dto.AgentRuntimeConfigDTO;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.service.agent.config.AgentMcpProperties;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.state.AgentStateStore;
import io.agentscope.core.tool.ToolBase;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * AgentScope Agent 构建参数测试。
 */
class AgentRuntimeFactoryTest {

    @Test
    void shouldBuildAgentFromImmutableVersion() {
        AgentRuntimeFactory factory = new AgentRuntimeFactory(
                new AgentMcpProperties(), mock(AgentStateStore.class));

        try (ReActAgent agent = factory.build(
                version(), "http://127.0.0.1:18080/v1", "test-key", null, List.of())) {
            assertThat(agent).isNotNull();
            assertThat(agent.getSysPrompt())
                    .startsWith("你是企业助手")
                    .contains("JYCloud 智能体运行规则")
                    .contains("当前 Agent 版本未绑定 MCP 工具");
            assertThat(agent.getMaxIters()).isEqualTo(4);
            assertThat(agent.getModel()).isNotNull();
        }
    }

    @Test
    void shouldTellModelAboutBoundMcpTools() {
        AgentRuntimeFactory.McpRuntimeTools tools = new AgentRuntimeFactory.McpRuntimeTools(
                "token",
                "7719",
                List.of(
                        new AgentRuntimeFactory.McpToolSpec(
                                1001L, "jy_user_get_by_keyword", "根据关键字查询用户", 1),
                        new AgentRuntimeFactory.McpToolSpec(
                                1002L, "jy_user_get_by_id", "根据用户ID查询用户", 2)));

        String prompt = AgentRuntimeFactory.buildSystemPrompt("你是企业助手", tools, false);

        assertThat(prompt)
                .contains("必须优先调用工具")
                .contains("不得模拟、推测或编造工具返回结果")
                .contains("根据关键字查询用户（jy_user_get_by_keyword，自动执行）")
                .contains("根据用户ID查询用户（jy_user_get_by_id，执行前确认）");
    }

    @Test
    void shouldRegisterProjectContextProposalOnlyForProjectRuntime() {
        AgentRuntimeFactory factory = new AgentRuntimeFactory(
                new AgentMcpProperties(), mock(AgentStateStore.class));
        ProjectContextProposalTool tool =
                new ProjectContextProposalTool(null, 9001L, 9L, 2001L, 4001L, 5001L, null);

        try (ReActAgent agent = factory.build(
                version(),
                "http://127.0.0.1:18080/v1",
                "test-key",
                null,
                List.of(tool))) {
            assertThat(agent.getToolkit().getToolNames())
                    .contains(ProjectContextProposalTool.TOOL_NAME);
            assertThat(agent.getSysPrompt())
                    .contains("该工具只会创建待确认提议，绝不会直接生效");
        }
    }

    @Test
    void shouldFilterMcpToolsByRemoteToolNameInsteadOfClientName() {
        ToolBase boundTool = mock(ToolBase.class);
        when(boundTool.isMcp()).thenReturn(true);
        when(boundTool.getName()).thenReturn("jy_user_get_by_id");
        when(boundTool.getMcpName()).thenReturn("jy-mcp");

        ToolBase unboundTool = mock(ToolBase.class);
        when(unboundTool.isMcp()).thenReturn(true);
        when(unboundTool.getName()).thenReturn("jy_user_apps");
        when(unboundTool.getMcpName()).thenReturn("jy-mcp");

        assertThat(AgentRuntimeFactory.shouldRemoveMcpTool(
                boundTool, Set.of("jy_user_get_by_id"))).isFalse();
        assertThat(AgentRuntimeFactory.shouldRemoveMcpTool(
                unboundTool, Set.of("jy_user_get_by_id"))).isTrue();
    }

    private AgentVersion version() {
        AgentVersion version = new AgentVersion();
        version.setAgentId(2001L);
        version.setVersionNo(2);
        version.setSystemPrompt("你是企业助手");
        version.setModelName("deepseek-chat");
        AgentModelParamsDTO params = new AgentModelParamsDTO();
        params.setTemperature(new BigDecimal("0.7"));
        params.setTopP(new BigDecimal("0.9"));
        params.setMaxTokens(2048);
        version.setModelParams(params);
        AgentRuntimeConfigDTO runtime = new AgentRuntimeConfigDTO();
        runtime.setMaxIterations(4);
        runtime.setTimeoutSeconds(60);
        version.setRuntimeConfig(runtime);
        return version;
    }
}
