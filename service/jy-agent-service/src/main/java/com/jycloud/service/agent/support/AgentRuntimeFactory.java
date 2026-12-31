package com.jycloud.service.agent.support;

import com.jycloud.api.agent.dto.AgentModelParamsDTO;
import com.jycloud.api.agent.dto.AgentRuntimeConfigDTO;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.service.agent.config.AgentMcpProperties;
import com.jycloud.tool.common.constant.HeaderConstant;
import com.jycloud.tool.common.constant.TokenConstant;
import com.jycloud.tool.common.exception.SysException;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.permission.PermissionBehavior;
import io.agentscope.core.permission.PermissionContextState;
import io.agentscope.core.permission.PermissionMode;
import io.agentscope.core.permission.PermissionRule;
import io.agentscope.core.state.AgentStateStore;
import io.agentscope.core.state.ConflictPolicy;
import io.agentscope.core.tool.AgentTool;
import io.agentscope.core.tool.ToolBase;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.core.tool.mcp.McpClientBuilder;
import io.agentscope.core.tool.mcp.McpClientWrapper;
import io.agentscope.extensions.model.openai.OpenAIChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 按不可变 Agent 版本构建一次请求使用的 AgentScope ReActAgent。
 *
 * <p>调用链：AgentChatRuntimeService → 本类 → OpenAIChatModel、Toolkit、
 * MCP Client、PermissionContextState/AgentStateStore。实例不跨请求复用。</p>
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AgentRuntimeFactory {

    private final AgentMcpProperties mcpProperties;
    private final AgentStateStore agentStateStore;

    /**
     * 构建一次性 Agent 实例。
     *
     * @param version Agent版本快照
     * @param baseUrl OpenAI兼容模型服务地址
     * @param apiKey 解密后的模型凭证
     * @param mcpTools 当前用户可调用且被版本绑定的 MCP 工具
     * @param builtInTools 仅项目会话注册的内置工具
     * @return AgentScope Agent实例
     */
    public ReActAgent build(
            AgentVersion version,
            String baseUrl,
            String apiKey,
            McpRuntimeTools mcpTools,
            List<Object> builtInTools) {
        AgentModelParamsDTO params = version.getModelParams();
        GenerateOptions.Builder options = GenerateOptions.builder()
                .stream(true);
        if (params != null) {
            if (params.getTemperature() != null) {
                options.temperature(params.getTemperature().doubleValue());
            }
            if (params.getTopP() != null) {
                options.topP(params.getTopP().doubleValue());
            }
            if (params.getMaxTokens() != null) {
                options.maxTokens(params.getMaxTokens());
            }
        }

        OpenAIChatModel model = OpenAIChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(baseUrl)
                .modelName(version.getModelName())
                .stream(true)
                .generateOptions(options.build())
                .build();

        AgentRuntimeConfigDTO runtime = version.getRuntimeConfig();
        int maxIterations = runtime == null || runtime.getMaxIterations() == null
                ? 1
                : runtime.getMaxIterations();
        Toolkit toolkit = new Toolkit();
        PermissionContextState permission = buildPermission(mcpTools);
        if (builtInTools != null) {
            builtInTools.forEach(toolkit::registerTool);
        }
        if (mcpTools != null && !mcpTools.tools().isEmpty()) {
            log.info("Agent版本绑定MCP工具: {}", mcpTools.tools());
            log.info("Agent版本绑定MCP工具: {}", mcpTools.tools());

            registerMcpTools(toolkit, mcpTools);
        }

        String systemPrompt = buildSystemPrompt(
                version.getSystemPrompt(),
                mcpTools,
                builtInTools != null && !builtInTools.isEmpty());
        return ReActAgent.builder()
                .name("agent-" + version.getAgentId() + "-v" + version.getVersionNo())
                .sysPrompt(systemPrompt)
                .model(model)
                .toolkit(toolkit)
                .stateStore(agentStateStore)
                .conflictPolicy(ConflictPolicy.FAIL)
                .maxIters(maxIterations)
                .permissionContext(permission)
                .build();
    }

    /**
     * 使用当前用户 JWT 连接 jy-mcp，再按 Agent 版本绑定裁剪实际暴露的工具。
     *
     * <p>MCP 服务负责角色权限，RuntimeFactory 负责版本绑定交集；初始化失败时
     * 关闭客户端并终止本次运行。</p>
     */
    private void registerMcpTools(Toolkit toolkit, McpRuntimeTools runtimeTools) {
        if (StringUtils.isAnyBlank(runtimeTools.token(), runtimeTools.clientId())) {
            throw new SysException("调用MCP工具缺少用户身份上下文");
        }
        McpClientWrapper client = null;
        try {
            client = McpClientBuilder.create("jy-mcp")
                    .streamableHttpTransport(mcpProperties.getServerUrl())
                    .header(TokenConstant.TOKEN, runtimeTools.token())
                    .header(HeaderConstant.CLIENT_ID, runtimeTools.clientId())
                    .initializationTimeout(mcpProperties.getInitializationTimeout())
                    .timeout(mcpProperties.getRequestTimeout())
                    .buildSync();
            toolkit.registerMcpClient(client)
                    .block(mcpProperties.getInitializationTimeout().plusSeconds(5));

            Set<String> allowed = runtimeTools.tools().stream()
                    .map(McpToolSpec::toolCode)
                    .collect(Collectors.toSet());
            for (String toolName : new ArrayList<>(toolkit.getToolNames())) {
                AgentTool tool = toolkit.getTool(toolName);
                if (shouldRemoveMcpTool(tool, allowed)) {
                    toolkit.removeTool(toolName);
                }
            }
            log.info("MCP工具加载完成，版本绑定={}，实际暴露={}", allowed, toolkit.getToolNames());
        } catch (Exception e) {
            if (client != null) {
                client.close();
            }
            throw new SysException("初始化MCP工具失败，请检查MCP服务和工具授权");
        }
    }

    /**
     * 判断是否应移除未绑定到当前 Agent 版本的 MCP 工具。
     *
     * <p>AgentScope 的 {@link ToolBase#getName()} 是 MCP 服务返回的工具名，
     * {@link ToolBase#getMcpName()} 是 MCP 客户端名，不能用于工具绑定过滤。</p>
     *
     * @param tool AgentScope工具
     * @param allowed 当前版本允许的MCP工具编码
     * @return true表示应移除
     */
    static boolean shouldRemoveMcpTool(AgentTool tool, Set<String> allowed) {
        if (!(tool instanceof ToolBase toolBase) || !toolBase.isMcp()) {
            return false;
        }
        String toolName = toolBase.getName();
        return allowed.stream().noneMatch(code ->
                toolName.equals(code) || toolName.endsWith("__" + code));
    }

    /**
     * 在用户配置的提示词后追加平台运行规则，避免模型否认当前会话已经加载的工具。
     *
     * @param agentPrompt Agent版本配置的系统提示词
     * @param runtimeTools 当前请求加载的MCP工具
     * @return 最终系统提示词
     */
    static String buildSystemPrompt(
            String agentPrompt,
            McpRuntimeTools runtimeTools,
            boolean hasProjectContextProposal) {
        StringBuilder prompt = new StringBuilder(StringUtils.defaultString(agentPrompt).trim());
        if (!prompt.isEmpty()) {
            prompt.append("\n\n");
        }
        prompt.append("""
                【JYCloud 智能体运行规则】
                1. 你当前运行在 JYCloud 企业智能体平台，平台已经为本次会话注入由管理员配置的 MCP 工具能力。
                2. 当用户请求查询、修改或执行操作，并且与可用工具匹配时，必须优先调用工具获取真实结果。
                3. 不得声称无法访问 MCP、本地工具或企业内部数据，也不得要求用户前往 Claude Desktop、Cursor、Cline 等外部客户端配置 MCP。
                4. 不得模拟、推测或编造工具返回结果。只有工具成功返回后，才能基于返回数据回答。
                5. 用户询问当前可用工具时，应根据下方工具清单直接回答，不需要调用额外工具。
                """);
        if (hasProjectContextProposal) {
            prompt.append("""

                    【项目长期上下文】
                    当前是项目会话。你可以调用 propose_project_context 提交值得长期保留的事实、偏好、
                    任务摘要、产物或引用。该工具只会创建待确认提议，绝不会直接生效。
                    不要提议密码、API Key、令牌等敏感信息，也不要保存普通闲聊。
                    """);
        }
        if (runtimeTools == null || runtimeTools.tools().isEmpty()) {
            prompt.append("\n当前 Agent 版本未绑定 MCP 工具。如果没有合适工具，应明确说明本 Agent 未配置对应能力，不得伪造数据。\n");
            return prompt.toString();
        }
        prompt.append("\n当前会话可用 MCP 工具：\n");
        for (McpToolSpec tool : runtimeTools.tools()) {
            String toolName = StringUtils.defaultIfBlank(tool.toolName(), tool.toolCode());
            String executionMode = Integer.valueOf(2).equals(tool.executionMode())
                    ? "执行前确认"
                    : "自动执行";
            prompt.append("- ")
                    .append(toolName)
                    .append("（")
                    .append(tool.toolCode())
                    .append("，")
                    .append(executionMode)
                    .append("）\n");
        }
        return prompt.toString();
    }

    /**
     * 将版本工具执行方式映射为 AgentScope ALLOW/ASK 权限规则。
     */
    private static PermissionContextState buildPermission(McpRuntimeTools runtimeTools) {
        PermissionContextState.Builder builder = PermissionContextState.builder()
                .mode(PermissionMode.DEFAULT);
        if (runtimeTools == null) {
            return builder.build();
        }
        for (McpToolSpec tool : runtimeTools.tools()) {
            PermissionBehavior behavior = Integer.valueOf(2).equals(tool.executionMode())
                    ? PermissionBehavior.ASK
                    : PermissionBehavior.ALLOW;
            PermissionRule rule = new PermissionRule(
                    tool.toolCode(), null, behavior, "agent-version-tool");
            if (PermissionBehavior.ASK == behavior) {
                builder.addAskRule(tool.toolCode(), rule);
            } else {
                builder.addAllowRule(tool.toolCode(), rule);
            }
        }
        return builder.build();
    }

    /**
     * 当前请求的 MCP 访问上下文。
     *
     * @param token 当前用户 Token
     * @param clientId 当前应用ID
     * @param tools Agent版本绑定的工具
     */
    public record McpRuntimeTools(String token, String clientId, List<McpToolSpec> tools) {
    }

    /**
     * Agent版本绑定的 MCP 工具。
     *
     * @param toolId 工具目录ID
     * @param toolCode 工具编码
     * @param toolName 工具名称
     * @param executionMode 执行方式
     */
    public record McpToolSpec(Long toolId, String toolCode, String toolName, Integer executionMode) {
    }
}
