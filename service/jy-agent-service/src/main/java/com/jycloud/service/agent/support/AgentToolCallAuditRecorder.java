package com.jycloud.service.agent.support;

import com.alibaba.fastjson2.JSON;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.entity.AgentRun;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.entity.AgentToolCall;
import com.jycloud.api.agent.vo.AgentApprovalToolVO;
import com.jycloud.service.agent.repository.mapper.AgentToolCallMapper;
import com.jycloud.service.agent.support.AgentRuntimeFactory.McpToolSpec;
import com.jycloud.tool.common.base.BaseEntity;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import io.agentscope.core.event.AgentEvent;
import io.agentscope.core.event.RequireUserConfirmEvent;
import io.agentscope.core.event.ToolCallDeltaEvent;
import io.agentscope.core.event.ToolCallEndEvent;
import io.agentscope.core.event.ToolCallStartEvent;
import io.agentscope.core.event.ToolResultDataDeltaEvent;
import io.agentscope.core.event.ToolResultEndEvent;
import io.agentscope.core.event.ToolResultTextDeltaEvent;
import io.agentscope.core.message.ToolResultState;
import io.agentscope.core.message.ToolUseBlock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * 将 AgentScope 工具事件转换为持久化审计记录。
 */
@Slf4j
@RequiredArgsConstructor
public class AgentToolCallAuditRecorder {

    private static final Set<Integer> TERMINAL_STATUSES = Set.of(
            AgentConstant.AGENT_TOOL_CALL_STATUS_SUCCESS,
            AgentConstant.AGENT_TOOL_CALL_STATUS_DENIED,
            AgentConstant.AGENT_TOOL_CALL_STATUS_FAILED,
            AgentConstant.AGENT_TOOL_CALL_STATUS_CANCELLED,
            AgentConstant.AGENT_TOOL_CALL_STATUS_EXPIRED);

    private final AgentToolCallMapper toolCallMapper;
    private final AgentSession session;
    private final AgentRun run;
    private final List<McpToolSpec> tools;
    private final AgentToolCallParameterCipher parameterCipher;
    private final LoginVal login;

    private final Map<String, ToolCallState> states = new ConcurrentHashMap<>();

    /**
     * 接收 AgentScope 工具事件并更新审计记录。
     *
     * @param event AgentScope事件
     */
    public void accept(AgentEvent event) {
        try {
            if (event instanceof ToolCallStartEvent start) {
                recordStart(start);
            } else if (event instanceof ToolCallDeltaEvent delta) {
                appendArguments(delta.getToolCallId(), delta.getDelta());
            } else if (event instanceof ToolCallEndEvent end) {
                updateArguments(end.getToolCallId());
            } else if (event instanceof ToolResultTextDeltaEvent delta) {
                appendResult(delta.getToolCallId(), delta.getDelta());
            } else if (event instanceof ToolResultDataDeltaEvent delta) {
                appendResult(delta.getToolCallId(), String.valueOf(delta.getData()));
            } else if (event instanceof ToolResultEndEvent end) {
                finish(end);
            }
        } catch (Exception e) {
            log.error("记录工具调用审计事件失败, runId={}, eventType={}, errorType={}",
                    run.getId(), event.getType(), e.getClass().getSimpleName());
        }
    }

    /**
     * 将尚未结束的工具调用标记为失败、取消或中断。
     *
     * @param status 终态
     * @param errorCode 错误码
     * @param errorMessage 错误摘要
     */
    public void finishPending(Integer status, String errorCode, String errorMessage) {
        states.forEach((toolCallId, state) -> {
            if (TERMINAL_STATUSES.contains(state.entity.getStatus())) {
                return;
            }
            state.entity.setStatus(status);
            state.entity.setErrorCode(errorCode);
            state.entity.setErrorMessage(StringUtils.abbreviate(errorMessage, 512));
            finishAndUpdate(state);
        });
        states.clear();
    }

    /**
     * 标记等待人工确认的工具调用，并加密保存恢复所需参数。
     *
     * @param event AgentScope确认事件
     * @param expiresAt 确认过期时间
     * @return 前端确认卡片使用的工具摘要
     */
    public List<AgentApprovalToolVO> markPending(
            RequireUserConfirmEvent event, LocalDateTime expiresAt) {
        List<AgentApprovalToolVO> result = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();
        for (ToolUseBlock toolCall : event.getToolCalls()) {
            ToolCallState state = findOrCreateState(toolCall.getId(), toolCall.getName());
            String rawArguments = JSON.toJSONString(
                    toolCall.getInput() == null ? Map.of() : toolCall.getInput());
            state.entity.setPermissionDecision(AgentConstant.AGENT_TOOL_PERMISSION_ASK);
            state.entity.setStatus(AgentConstant.AGENT_TOOL_CALL_STATUS_PENDING_CONFIRM);
            state.entity.setArgsSummary(
                    AgentToolCallSummarySupport.summarizeArguments(rawArguments));
            state.entity.setArgsHash(AgentToolCallSummarySupport.sha256(rawArguments));
            state.entity.setArgsCipher(parameterCipher.encrypt(
                    rawArguments, session.getTenantId(), toolCall.getId()));
            state.entity.setApprovalRequestedAt(now);
            state.entity.setApprovalExpiresAt(expiresAt);
            update(state);

            AgentApprovalToolVO tool = new AgentApprovalToolVO();
            tool.setToolCallId(toolCall.getId());
            tool.setToolName(state.entity.getToolName());
            tool.setArgsSummary(state.entity.getArgsSummary());
            result.add(tool);
        }
        return result;
    }

    /**
     * 记录人工确认结果。
     *
     * @param decision 1=批准 2=拒绝
     * @param approvedBy 确认人ID
     * @param comment 确认备注
     */
    public void recordApprovalDecision(Integer decision, Long approvedBy, String comment) {
        LocalDateTime now = LocalDateTime.now();
        boolean approved = AgentConstant.AGENT_APPROVAL_DECISION_APPROVE.equals(decision);
        states.forEach((toolCallId, state) -> {
            if (!AgentConstant.AGENT_TOOL_CALL_STATUS_PENDING_CONFIRM.equals(
                    state.entity.getStatus())) {
                return;
            }
            state.entity.setApprovedBy(approvedBy);
            state.entity.setApprovedAt(now);
            state.entity.setApprovalComment(StringUtils.abbreviate(comment, 512));
            state.entity.setStatus(approved
                    ? AgentConstant.AGENT_TOOL_CALL_STATUS_EXECUTING
                    : AgentConstant.AGENT_TOOL_CALL_STATUS_DENIED);
            if (!approved) {
                state.entity.setErrorCode("TOOL_CALL_DENIED");
                state.entity.setErrorMessage("用户拒绝执行工具");
                finishAndUpdate(state);
            } else {
                update(state);
            }
        });
    }

    /**
     * 从数据库恢复待确认工具调用，用于服务重启后继续审计更新。
     *
     * @param toolCalls 待确认工具调用记录
     */
    public void hydratePending(List<AgentToolCall> toolCalls) {
        if (toolCalls == null) {
            return;
        }
        for (AgentToolCall toolCall : toolCalls) {
            states.put(toolCall.getAgentToolCallId(), new ToolCallState(toolCall));
        }
    }

    private void recordStart(ToolCallStartEvent event) {
        findOrCreateState(event.getToolCallId(), event.getToolCallName());
    }

    private ToolCallState findOrCreateState(String toolCallId, String toolCallName) {
        if (StringUtils.isBlank(toolCallId)) {
            throw new IllegalArgumentException("toolCallId不能为空");
        }
        ToolCallState existing = states.get(toolCallId);
        if (existing != null) {
            return existing;
        }
        LocalDateTime now = LocalDateTime.now();
        McpToolSpec spec = findTool(toolCallName);
        AgentToolCall entity = new AgentToolCall();
        entity.setUserId(session.getUserId());
        entity.setSessionId(session.getId());
        entity.setRunId(run.getId());
        entity.setAgentToolCallId(toolCallId);
        boolean projectContextProposal =
                ProjectContextProposalTool.TOOL_NAME.equals(toolCallName);
        entity.setToolSource(projectContextProposal
                ? AgentConstant.AGENT_TOOL_SOURCE_BUILTIN
                : AgentConstant.AGENT_TOOL_SOURCE_MCP);
        entity.setToolId(spec == null ? null : spec.toolId());
        entity.setToolCode(projectContextProposal
                ? ProjectContextProposalTool.TOOL_NAME
                : StringUtils.defaultIfBlank(
                        spec == null ? null : spec.toolCode(), toolCallName));
        entity.setToolName(projectContextProposal
                ? "提议项目上下文"
                : StringUtils.defaultIfBlank(
                        spec == null ? null : spec.toolName(), toolCallName));
        Integer permission = spec != null
                && AgentConstant.AGENT_TOOL_EXECUTION_CONFIRM.equals(spec.executionMode())
                ? AgentConstant.AGENT_TOOL_PERMISSION_ASK
                : AgentConstant.AGENT_TOOL_PERMISSION_ALLOW;
        entity.setPermissionDecision(permission);
        entity.setStatus(AgentConstant.AGENT_TOOL_PERMISSION_ASK.equals(permission)
                ? AgentConstant.AGENT_TOOL_CALL_STATUS_PENDING_CONFIRM
                : AgentConstant.AGENT_TOOL_CALL_STATUS_EXECUTING);
        entity.setStartedAt(now);
        fillCreateAudit(entity, now);
        withLoginContext(() -> toolCallMapper.insert(entity));
        ToolCallState state = new ToolCallState(entity);
        states.put(toolCallId, state);
        return state;
    }

    private void appendArguments(String toolCallId, String delta) {
        ToolCallState state = states.get(toolCallId);
        if (state != null && delta != null) {
            state.arguments.append(delta);
        }
    }

    private void appendResult(String toolCallId, String delta) {
        ToolCallState state = states.get(toolCallId);
        if (state != null && delta != null) {
            state.result.append(delta);
        }
    }

    private void updateArguments(String toolCallId) {
        ToolCallState state = states.get(toolCallId);
        if (state == null) {
            return;
        }
        String rawArguments = state.arguments.toString();
        state.entity.setArgsSummary(AgentToolCallSummarySupport.summarizeArguments(rawArguments));
        state.entity.setArgsHash(AgentToolCallSummarySupport.sha256(rawArguments));
        update(state);
    }

    private void finish(ToolResultEndEvent event) {
        ToolCallState state = states.get(event.getToolCallId());
        if (state == null) {
            return;
        }
        updateArguments(event.getToolCallId());
        state.entity.setStatus(toStatus(event.getState()));
        state.entity.setResultSummary(
                AgentToolCallSummarySupport.summarizeResult(state.result.toString()));
        if (ToolResultState.ERROR.equals(event.getState())) {
            state.entity.setErrorCode("TOOL_CALL_FAILED");
            state.entity.setErrorMessage("工具调用失败");
        } else if (ToolResultState.DENIED.equals(event.getState())) {
            state.entity.setErrorCode("TOOL_CALL_DENIED");
            state.entity.setErrorMessage("工具调用被拒绝");
        } else if (ToolResultState.INTERRUPTED.equals(event.getState())) {
            state.entity.setErrorCode("TOOL_CALL_INTERRUPTED");
            state.entity.setErrorMessage("工具调用已中断");
        }
        finishAndUpdate(state);
        states.remove(event.getToolCallId());
    }

    private void finishAndUpdate(ToolCallState state) {
        LocalDateTime now = LocalDateTime.now();
        state.entity.setFinishedAt(now);
        state.entity.setDurationMs(durationMs(state.entity.getStartedAt(), now));
        update(state);
    }

    private void update(ToolCallState state) {
        state.entity.setUpdateUid(session.getUserId());
        state.entity.setUpdateTime(LocalDateTime.now());
        withLoginContext(() -> toolCallMapper.updateById(state.entity));
    }

    private McpToolSpec findTool(String toolName) {
        if (StringUtils.isBlank(toolName)) {
            return null;
        }
        return tools.stream()
                .filter(tool -> toolName.equals(tool.toolCode())
                        || toolName.endsWith("__" + tool.toolCode()))
                .findFirst()
                .orElse(null);
    }

    private Integer toStatus(ToolResultState state) {
        if (ToolResultState.SUCCESS.equals(state)) {
            return AgentConstant.AGENT_TOOL_CALL_STATUS_SUCCESS;
        }
        if (ToolResultState.DENIED.equals(state)) {
            return AgentConstant.AGENT_TOOL_CALL_STATUS_DENIED;
        }
        if (ToolResultState.INTERRUPTED.equals(state)) {
            return AgentConstant.AGENT_TOOL_CALL_STATUS_CANCELLED;
        }
        return AgentConstant.AGENT_TOOL_CALL_STATUS_FAILED;
    }

    private void fillCreateAudit(AgentToolCall entity, LocalDateTime now) {
        entity.setTenantId(session.getTenantId());
        entity.setCreateUid(session.getUserId());
        entity.setCreateTime(now);
        entity.setUpdateUid(session.getUserId());
        entity.setUpdateTime(now);
        entity.setDeleteFlag((byte) 0);
        entity.setDeleteTime(BaseEntity.NOT_DELETED_TIME);
    }

    private <T> T withLoginContext(Supplier<T> action) {
        UserContext.set(login);
        try {
            return action.get();
        } finally {
            UserContext.clear();
        }
    }

    private static int durationMs(LocalDateTime startedAt, LocalDateTime finishedAt) {
        if (startedAt == null || finishedAt == null) {
            return 0;
        }
        long value = Duration.between(startedAt, finishedAt).toMillis();
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }

    private static final class ToolCallState {

        private final AgentToolCall entity;
        private final StringBuilder arguments = new StringBuilder();
        private final StringBuilder result = new StringBuilder();

        private ToolCallState(AgentToolCall entity) {
            this.entity = entity;
        }
    }
}
