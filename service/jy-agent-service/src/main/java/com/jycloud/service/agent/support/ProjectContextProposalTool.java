package com.jycloud.service.agent.support;

import com.jycloud.api.agent.dto.AgentProjectContextFormDTO;
import com.jycloud.service.agent.service.AgentProjectContextService;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.tool.Tool;
import io.agentscope.core.tool.ToolParam;
import org.apache.commons.lang3.StringUtils;

/**
 * 项目会话内置工具：向当前项目提交一条待用户确认的长期上下文。
 *
 * <p>工具只创建待确认提议，不能直接激活上下文。项目和用户身份来自服务端会话，
 * 不接受模型通过参数指定，避免跨项目或跨用户写入。</p>
 */
public class ProjectContextProposalTool {

    public static final String TOOL_NAME = "propose_project_context";

    private final AgentProjectContextService projectContextService;
    private final Long projectId;
    private final Long userId;
    private final Long agentId;
    private final Long sessionId;
    private final Long messageId;
    private final LoginVal login;

    /**
     * 为一次项目会话创建提议工具实例；所有身份参数必须来自服务端会话。
     */
    public ProjectContextProposalTool(
            AgentProjectContextService projectContextService,
            Long projectId,
            Long userId,
            Long agentId,
            Long sessionId,
            Long messageId,
            LoginVal login) {
        this.projectContextService = projectContextService;
        this.projectId = projectId;
        this.userId = userId;
        this.agentId = agentId;
        this.sessionId = sessionId;
        this.messageId = messageId;
        this.login = login;
    }

    /**
     * 创建一条待用户确认的项目上下文提议。
     *
     * <p>工具内部恢复可信登录上下文，避免 AgentScope 异步线程丢失 tenant/user；
     * 工具拒绝空内容、非法类型以及非项目会话调用。</p>
     */
    @Tool(
            name = TOOL_NAME,
            description = """
                    当项目会话中出现值得长期保留、后续仍会复用的事实、偏好、任务摘要、产物或引用时，
                    提议将其保存到当前项目。此工具只创建待确认记录，不会立即生效。
                    不得提议密码、API Key、令牌等敏感信息，也不要把普通闲聊写入项目上下文。
                    """)
    public String propose(
            @ToolParam(
                    name = "context_type",
                    required = true,
                    description = "类型 1=事实 2=偏好 3=任务摘要 4=产物 5=引用")
            Integer contextType,
            @ToolParam(
                    name = "title",
                    required = false,
                    description = "简短标题，最多255个字符")
            String title,
            @ToolParam(
                    name = "content",
                    required = true,
                    description = "需要长期保留的完整内容")
            String content,
            RuntimeContext runtimeContext) {
        if (projectId == null) {
            throw new SysException("当前不是项目会话，不能保存项目上下文");
        }
        if (contextType == null || contextType < 1 || contextType > 5) {
            throw new SysException("项目上下文类型不正确");
        }
        if (StringUtils.isBlank(content)) {
            throw new SysException("项目上下文内容不能为空");
        }

        AgentProjectContextFormDTO dto = new AgentProjectContextFormDTO();
        dto.setContextType(contextType);
        dto.setTitle(StringUtils.abbreviate(StringUtils.trimToNull(title), 255));
        dto.setContent(StringUtils.trim(content));
        Long proposalId = withLoginContext(() -> projectContextService.createProposal(
                projectId, userId, agentId, sessionId, messageId, dto));
        return "已提交项目上下文提议，待用户确认后生效。提议ID=" + proposalId;
    }

    private <T> T withLoginContext(java.util.function.Supplier<T> action) {
        LoginVal previous = UserContext.get();
        UserContext.set(login);
        try {
            return action.get();
        } finally {
            if (previous == null) {
                UserContext.clear();
            } else {
                UserContext.set(previous);
            }
        }
    }
}
