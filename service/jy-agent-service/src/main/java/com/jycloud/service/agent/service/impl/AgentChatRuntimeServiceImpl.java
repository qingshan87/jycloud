package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentApprovalDTO;
import com.jycloud.api.agent.entity.AgentMessage;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentRun;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.entity.AgentToolCall;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.entity.AgentVersionTool;
import com.jycloud.api.agent.vo.AgentChatStreamEventVO;
import com.jycloud.api.agent.vo.AgentApprovalToolVO;
import com.jycloud.service.agent.repository.mapper.AgentModelConfigMapper;
import com.jycloud.service.agent.repository.mapper.AgentMessageMapper;
import com.jycloud.service.agent.repository.mapper.AgentRunMapper;
import com.jycloud.service.agent.repository.mapper.AgentToolCallMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.service.AgentAccessGrantService;
import com.jycloud.service.agent.service.AgentChatRuntimeService;
import com.jycloud.service.agent.service.AgentProjectContextService;
import com.jycloud.service.agent.service.AgentProjectContextService.ProjectContextSnapshot;
import com.jycloud.service.agent.service.AgentSessionService;
import com.jycloud.service.agent.service.AgentVersionToolService;
import com.jycloud.service.agent.support.AgentModelCredentialCipher;
import com.jycloud.service.agent.support.AgentPendingApprovalRegistry;
import com.jycloud.service.agent.support.AgentPendingApprovalRegistry.PendingApproval;
import com.jycloud.service.agent.support.AgentRuntimeFactory;
import com.jycloud.service.agent.support.AgentSessionLockManager;
import com.jycloud.service.agent.support.AgentToolCallAuditRecorder;
import com.jycloud.service.agent.support.AgentToolCallParameterCipher;
import com.jycloud.service.agent.support.AgentRuntimeFactory.McpRuntimeTools;
import com.jycloud.service.agent.support.AgentRuntimeFactory.McpToolSpec;
import com.jycloud.service.agent.support.ProjectContextProposalTool;
import com.jycloud.tool.common.base.BaseEntity;
import com.jycloud.tool.common.base.TenantEntity;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.event.AgentEndEvent;
import io.agentscope.core.event.AgentEvent;
import io.agentscope.core.event.AgentStartEvent;
import io.agentscope.core.event.ConfirmResult;
import io.agentscope.core.event.ModelCallEndEvent;
import io.agentscope.core.event.RequireUserConfirmEvent;
import io.agentscope.core.event.TextBlockDeltaEvent;
import io.agentscope.core.event.ToolCallStartEvent;
import io.agentscope.core.event.ToolResultEndEvent;
import io.agentscope.core.message.AssistantMessage;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.UserMessage;
import io.agentscope.core.state.AgentStateStore;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.SignalType;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/**
 * Agent 会话 Runtime 实现。
 *
 * <p>调用链：AgentSessionController SSE 接口 → 本类 → 会话锁、授权、项目上下文、
 * AgentRuntimeFactory、AgentScope → 消息/Run/工具审计 Mapper。每次请求以数据库
 * 最终消息重建输入，以 Redis 保存 AgentScope 中间状态，并把 AgentScope 事件转换为
 * JYCloud 稳定 SSE 事件。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentChatRuntimeServiceImpl implements AgentChatRuntimeService {

    private static final int HISTORY_MESSAGE_LIMIT = 40;
    private static final Duration APPROVAL_TIMEOUT = Duration.ofSeconds(120);

    private final AgentAccessGrantService accessGrantService;
    private final AgentSessionService sessionService;
    private final AgentVersionMapper versionMapper;
    private final AgentModelConfigMapper modelConfigMapper;
    private final AgentMessageMapper messageMapper;
    private final AgentRunMapper runMapper;
    private final AgentToolCallMapper toolCallMapper;
    private final AgentModelCredentialCipher credentialCipher;
    private final AgentRuntimeFactory runtimeFactory;
    private final AgentVersionToolService versionToolService;
    private final AgentToolCallParameterCipher toolParameterCipher;
    private final AgentPendingApprovalRegistry approvalRegistry;
    private final AgentStateStore agentStateStore;
    private final AgentSessionLockManager sessionLockManager;
    private final AgentProjectContextService projectContextService;

    /**
     * 发起一轮新消息运行。
     *
     * <p>同步完成会话校验、锁、历史读取、Run 和用户消息落库、Agent 构建；
     * 返回的 Flux 负责后续流式事件。调用方异常时不会遗留 Redis 会话锁。</p>
     */
    @Override
    public Flux<AgentChatStreamEventVO> streamMessage(Long sessionId, String content) {
        if (sessionId == null) {
            throw new SysException("会话ID不能为空");
        }
        String message = StringUtils.trimToNull(content);
        if (message == null) {
            throw new SysException("消息内容不能为空");
        }
        try {
            return prepareStream(sessionId, message);
        } catch (RuntimeException e) {
            throw e;
        }
    }

    /**
     * 处理工具调用人工确认并恢复原 Run。
     *
     * <p>优先从内存 Registry 读取暂停现场；服务重启后按数据库待确认工具和
     * Redis AgentState 恢复。确认结果写入审计后把 ConfirmResult 交回 AgentScope。</p>
     */
    @Override
    public Flux<AgentChatStreamEventVO> resumeApproval(Long sessionId, AgentApprovalDTO dto) {
        if (sessionId == null) {
            throw new SysException("会话ID不能为空");
        }
        LoginVal login = copyLoginContext();
        Long userId = currentUserId();
        AgentSession session = requireOwnedRunningSession(sessionId, userId);
        AgentSessionLockManager.LockHandle lock = sessionLockManager.lock(
                session.getTenantId(), userId, sessionId);
        PendingApproval pending = approvalRegistry.take(
                session.getTenantId(), userId, sessionId);
        if (pending == null) {
            try {
                pending = recoverPendingApproval(session, userId, login);
            } catch (RuntimeException e) {
                lock.close();
                throw e;
            }
        }
        if (pending == null) {
            lock.close();
            throw new SysException("确认请求不存在、已处理或已过期");
        }
        if (pending.expiresAt().isBefore(LocalDateTime.now())) {
            lock.close();
            expireApproval(pending);
            throw new SysException("工具确认已过期");
        }
        boolean approved = AgentConstant.AGENT_APPROVAL_DECISION_APPROVE.equals(dto.getDecision());
        try {
            pending.auditRecorder().recordApprovalDecision(
                    dto.getDecision(), userId, dto.getComment());
            List<ConfirmResult> results = pending.toolCalls().stream()
                    .map(toolCall -> new ConfirmResult(
                            approved, toolCall, List.of(),
                            StringUtils.defaultString(dto.getComment())))
                    .toList();
            UserMessage resumeMessage = UserMessage.builder()
                    .textContent(approved ? "approved" : "denied")
                    .metadata(Map.of(Msg.METADATA_CONFIRM_RESULTS, results))
                    .build();
            Flux<AgentEvent> source = pending.agent()
                    .streamEvents(List.of(resumeMessage), pending.runtimeContext());
            return processAgentEvents(
                    source,
                    session,
                    pending.run(),
                    pending.auditRecorder(),
                    pending.agent(),
                    pending.runtimeContext(),
                    pending.replyId(),
                    pending.assistantContent(),
                    pending.finalized(),
                    login,
                    false)
                    .doFinally(signal -> lock.close());
        } catch (RuntimeException e) {
            PendingApproval failedPending = pending;
            withLoginContext(login, () -> {
                if (failedPending.finalized().compareAndSet(false, true)) {
                    failedPending.auditRecorder().finishPending(
                            AgentConstant.AGENT_TOOL_CALL_STATUS_FAILED,
                            "TOOL_CONFIRM_RESUME_FAILED",
                            "工具确认恢复失败");
                    updateRunFailure(
                            failedPending.run(),
                            AgentConstant.AGENT_RUN_STATUS_FAILED,
                            "TOOL_CONFIRM_RESUME_FAILED",
                            "工具确认恢复失败");
                }
                return null;
            });
            lock.close();
            pending.agent().close();
            throw e;
        }
    }

    /**
     * 从数据库待确认工具恢复暂停运行。
     *
     * <p>用于当前实例 Registry 丢失的场景；状态、模型、授权或确认期限不满足时
     * 拒绝恢复并更新失败状态。</p>
     */
    private PendingApproval recoverPendingApproval(
            AgentSession session, Long userId, LoginVal login) {
        List<AgentToolCall> pendingCalls = toolCallMapper.selectList(
                new LambdaQueryWrapper<AgentToolCall>()
                        .eq(AgentToolCall::getSessionId, session.getId())
                        .eq(AgentToolCall::getUserId, userId)
                        .eq(AgentToolCall::getStatus,
                                AgentConstant.AGENT_TOOL_CALL_STATUS_PENDING_CONFIRM)
                        .orderByAsc(AgentToolCall::getStartedAt));
        if (pendingCalls == null || pendingCalls.isEmpty()) {
            return null;
        }
        LocalDateTime expiresAt = pendingCalls.stream()
                .map(AgentToolCall::getApprovalExpiresAt)
                .filter(Objects::nonNull)
                .min(Comparator.naturalOrder())
                .orElse(LocalDateTime.now());
        AgentRun run = runMapper.selectById(pendingCalls.get(0).getRunId());
        if (run == null) {
            throw new SysException("待确认工具关联的运行记录不存在");
        }
        if (!expiresAt.isAfter(LocalDateTime.now())) {
            markPersistedApprovalExpired(pendingCalls, run, login);
            throw new SysException("工具确认已过期");
        }

        String stateUserId = session.getTenantId() + ":" + userId;
        if (!agentStateStore.exists(stateUserId, String.valueOf(session.getId()))) {
            throw new SysException("会话AgentState不存在，无法恢复工具确认");
        }
        AgentVersion version = versionMapper.selectById(session.getAgentVersionId());
        AgentModelConfig modelConfig = version == null
                ? null
                : modelConfigMapper.selectById(version.getModelConfigId());
        String modelError = version == null
                ? "会话固定的Agent版本不存在"
                : validateModelConfig(version, modelConfig);
        if (modelError != null) {
            throw new SysException(modelError);
        }
        String apiKey;
        try {
            apiKey = credentialCipher.decrypt(
                    modelConfig.getCredentialCipher(),
                    session.getTenantId(),
                    modelConfig.getConfigCode());
        } catch (Exception e) {
            throw new SysException("模型配置不可用，请检查模型凭证");
        }
        McpRuntimeTools mcpTools = mcpRuntimeTools(version.getId(), login);
        ReActAgent agent = runtimeFactory.build(
                version,
                modelConfig.getBaseUrl(),
                apiKey,
                mcpTools,
                builtInTools(session, userId, login, null));
        RuntimeContext runtimeContext = buildRuntimeContext(session, userId, run);
        AgentToolCallAuditRecorder audit = new AgentToolCallAuditRecorder(
                toolCallMapper, session, run, mcpTools.tools(), toolParameterCipher, login);
        audit.hydratePending(pendingCalls);

        List<io.agentscope.core.message.ToolUseBlock> toolCalls = pendingCalls.stream()
                .map(toolCall -> recoverToolUseBlock(session.getTenantId(), toolCall))
                .toList();
        return new PendingApproval(
                session.getId(),
                userId,
                session.getTenantId(),
                agent,
                runtimeContext,
                session,
                run,
                login,
                toolCalls,
                audit,
                new AtomicReference<>(run.getAgentReplyId()),
                new StringBuilder(),
                new AtomicBoolean(),
                expiresAt);
    }

    private io.agentscope.core.message.ToolUseBlock recoverToolUseBlock(
            String tenantId, AgentToolCall toolCall) {
        String rawArguments = toolParameterCipher.decrypt(
                toolCall.getArgsCipher(), tenantId, toolCall.getAgentToolCallId());
        JSONObject object = JSON.parseObject(rawArguments);
        return new io.agentscope.core.message.ToolUseBlock(
                toolCall.getAgentToolCallId(),
                toolCall.getToolCode(),
                object == null ? new HashMap<>() : new HashMap<>(object));
    }

    private void markPersistedApprovalExpired(
            List<AgentToolCall> toolCalls, AgentRun run, LoginVal login) {
        withLoginContext(login, () -> {
            LocalDateTime now = LocalDateTime.now();
            for (AgentToolCall toolCall : toolCalls) {
                toolCall.setStatus(AgentConstant.AGENT_TOOL_CALL_STATUS_EXPIRED);
                toolCall.setErrorCode("APPROVAL_EXPIRED");
                toolCall.setErrorMessage("工具确认已过期");
                toolCall.setFinishedAt(now);
                toolCall.setUpdateUid(run.getUserId());
                toolCall.setUpdateTime(now);
                toolCallMapper.updateById(toolCall);
            }
            if (AgentConstant.AGENT_RUN_STATUS_RUNNING.equals(run.getStatus())) {
                updateRunFailure(
                        run,
                        AgentConstant.AGENT_RUN_STATUS_INTERRUPTED,
                        "APPROVAL_EXPIRED",
                        "工具确认已过期，运行已中断");
            }
            return null;
        });
    }

    /**
     * 构建一轮新消息的完整运行上下文。
     *
     * <p>顺序为：会话锁 → 清理旧 AgentState → 权限/版本校验 → 历史与项目上下文
     * → 创建 Run/用户消息 → 首次标题 → 模型校验 → MCP 工具 → ReActAgent → SSE。</p>
     */
    private Flux<AgentChatStreamEventVO> prepareStream(Long sessionId, String content) {
        LoginVal login = copyLoginContext();
        Long userId = currentUserId();
        AgentSession session = requireOwnedRunningSession(sessionId, userId);
        if (approvalRegistry.hasPending(session.getTenantId(), userId, sessionId)) {
            throw new SysException("当前会话有待确认的工具调用，请先处理");
        }

        AgentSessionLockManager.LockHandle lock = sessionLockManager.lock(
                session.getTenantId(), userId, sessionId);
        try {
            String stateUserId = session.getTenantId() + ":" + userId;
            agentStateStore.delete(stateUserId, String.valueOf(sessionId));
            accessGrantService.assertCanUseAgent(session.getAgentId());
            AgentVersion version = versionMapper.selectById(session.getAgentVersionId());
            if (version == null || !session.getAgentId().equals(version.getAgentId())) {
                throw new SysException("会话固定的Agent版本不存在");
            }

            List<AgentMessage> historyDesc = loadHistory(sessionId, userId);
            int maxSequence = historyDesc.isEmpty() || historyDesc.get(0).getSequenceNo() == null
                    ? 0
                    : historyDesc.get(0).getSequenceNo();
            ProjectContextSnapshot projectContext = session.getProjectId() == null
                    ? new ProjectContextSnapshot("", List.of())
                    : projectContextService.buildSnapshot(
                            session.getProjectId(), userId, content);
            AgentRun run = createRun(session, version);
            if (!projectContext.isEmpty()) {
                run.setGenerateReason(
                        "project_context_ids=" + projectContext.contextIds());
            }
            Long userMessageId = saveUserMessage(session, run, maxSequence + 1, content);
            boolean firstUserMessage = historyDesc.stream().noneMatch(message ->
                    AgentConstant.AGENT_MESSAGE_ROLE_USER.equals(message.getMessageRole()));
            boolean initialTitle = StringUtils.isBlank(session.getTitle())
                    || "新会话".equals(session.getTitle());
            updateSessionLastMessage(
                    session,
                    run.getStartedAt(),
                    firstUserMessage && initialTitle ? buildSessionTitle(content) : null);
            AgentChatStreamEventVO started = AgentChatStreamEventVO.of(
                    "run.started", sessionId, run.getId(), "开始处理消息");

            AgentModelConfig modelConfig = modelConfigMapper.selectById(version.getModelConfigId());
            String modelError = validateModelConfig(version, modelConfig);
            if (modelError != null) {
                return failureFlux(
                        session, run, null, "MODEL_CONFIG_UNAVAILABLE", modelError, login)
                        .doFinally(signal -> lock.close());
            }

            String apiKey;
            try {
                apiKey = credentialCipher.decrypt(
                        modelConfig.getCredentialCipher(),
                        session.getTenantId(),
                        modelConfig.getConfigCode());
            } catch (Exception e) {
                return failureFlux(
                        session,
                        run,
                        null,
                        "MODEL_CONFIG_INVALID",
                        "模型配置不可用，请检查模型凭证",
                        login).doFinally(signal -> lock.close());
            }

            McpRuntimeTools mcpTools = mcpRuntimeTools(version.getId(), login);
            ReActAgent agent;
            try {
                agent = runtimeFactory.build(
                        version,
                        modelConfig.getBaseUrl(),
                        apiKey,
                        mcpTools,
                        builtInTools(session, userId, login, userMessageId));
            } catch (Exception e) {
                return failureFlux(
                        session,
                        run,
                        null,
                        "MCP_RUNTIME_INIT_FAILED",
                        e instanceof SysException
                                ? e.getMessage()
                                : "MCP工具初始化失败，请稍后重试",
                        login).doFinally(signal -> lock.close());
            }

            List<Msg> messages = buildMessages(historyDesc, content);
            if (!projectContext.isEmpty()) {
                messages.add(messages.size() - 1, new UserMessage(projectContext.prompt()));
            }
            RuntimeContext runtimeContext = buildRuntimeContext(session, userId, run);

            AtomicReference<String> replyId = new AtomicReference<>();
            StringBuilder assistantContent = new StringBuilder();
            AtomicBoolean finalized = new AtomicBoolean();
            AgentToolCallAuditRecorder toolAudit = new AgentToolCallAuditRecorder(
                    toolCallMapper, session, run, mcpTools.tools(), toolParameterCipher, login);
            int timeoutSeconds = version.getRuntimeConfig() == null
                    || version.getRuntimeConfig().getTimeoutSeconds() == null
                    ? 120
                    : version.getRuntimeConfig().getTimeoutSeconds();

            return processAgentEvents(
                    agent.streamEvents(messages, runtimeContext),
                    session,
                    run,
                    toolAudit,
                    agent,
                    runtimeContext,
                    replyId,
                    assistantContent,
                    finalized,
                    login,
                    true,
                    timeoutSeconds,
                    started).doFinally(signal -> lock.close());
        } catch (RuntimeException e) {
            lock.close();
            throw e;
        }
    }

    /**
     * 将 AgentScope 事件流转换为 JYCloud 事件，并统一处理暂停、完成、失败和取消。
     */
    private Flux<AgentChatStreamEventVO> processAgentEvents(
            Flux<AgentEvent> source,
            AgentSession session,
            AgentRun run,
            AgentToolCallAuditRecorder toolAudit,
            ReActAgent agent,
            RuntimeContext runtimeContext,
            AtomicReference<String> replyId,
            StringBuilder assistantContent,
            AtomicBoolean finalized,
            LoginVal login,
            boolean includeStarted) {
        return processAgentEvents(
                source,
                session,
                run,
                toolAudit,
                agent,
                runtimeContext,
                replyId,
                assistantContent,
                finalized,
                login,
                includeStarted,
                120,
                null);
    }

    private Flux<AgentChatStreamEventVO> processAgentEvents(
            Flux<AgentEvent> source,
            AgentSession session,
            AgentRun run,
            AgentToolCallAuditRecorder toolAudit,
            ReActAgent agent,
            RuntimeContext runtimeContext,
            AtomicReference<String> replyId,
            StringBuilder assistantContent,
            AtomicBoolean finalized,
            LoginVal login,
            boolean includeStarted,
            int timeoutSeconds,
            AgentChatStreamEventVO started) {
        AtomicBoolean waitingApproval = new AtomicBoolean();
        AtomicInteger inputTokens = new AtomicInteger(tokenValue(run.getInputTokens()));
        AtomicInteger outputTokens = new AtomicInteger(tokenValue(run.getOutputTokens()));
        Flux<AgentChatStreamEventVO> events = source
                .flatMap(event -> {
                    captureTokenUsage(event, run, inputTokens, outputTokens);
                    captureEvent(event, replyId, assistantContent);
                    if (event instanceof RequireUserConfirmEvent confirm) {
                        persistRunTokenUsage(run, login);
                        LocalDateTime expiresAt = LocalDateTime.now().plus(APPROVAL_TIMEOUT);
                        List<AgentApprovalToolVO> tools =
                                toolAudit.markPending(confirm, expiresAt);
                        PendingApproval pending = new PendingApproval(
                                session.getId(),
                                session.getUserId(),
                                session.getTenantId(),
                                agent,
                                runtimeContext,
                                session,
                                run,
                                login,
                                List.copyOf(confirm.getToolCalls()),
                                toolAudit,
                                replyId,
                                assistantContent,
                                finalized,
                                expiresAt);
                        approvalRegistry.register(
                                pending,
                                APPROVAL_TIMEOUT,
                                () -> expireApproval(pending));
                        waitingApproval.set(true);

                        AgentChatStreamEventVO approval = AgentChatStreamEventVO.of(
                                "approval.required",
                                session.getId(),
                                run.getId(),
                                "工具调用等待确认");
                        approval.setReplyId(confirm.getReplyId());
                        approval.setApprovalExpiresAt(expiresAt);
                        approval.setApprovalTools(tools);
                        return Flux.just(approval);
                    }
                    toolAudit.accept(event);
                    return Flux.just(mapEvent(event, session.getId(), run.getId()));
                })
                .concatWith(Flux.defer(() -> {
                    if (waitingApproval.get()) {
                        return Flux.empty();
                    }
                    return Flux.just(completeRun(
                            session,
                            run,
                            replyId.get(),
                            assistantContent.toString(),
                            finalized,
                            toolAudit,
                            login));
                }))
                .timeout(Duration.ofSeconds(timeoutSeconds))
                .onErrorResume(error -> {
                    if (waitingApproval.compareAndSet(true, false)) {
                        approvalRegistry.remove(
                                session.getTenantId(), session.getUserId(), session.getId());
                    }
                    return Mono.just(failRun(
                            session,
                            run,
                            replyId.get(),
                            error instanceof TimeoutException
                                    ? "MODEL_TIMEOUT"
                                    : "MODEL_CALL_FAILED",
                            error instanceof TimeoutException
                                    ? "模型响应超时，请稍后重试"
                                    : "模型调用失败，请检查模型配置或稍后重试",
                            finalized,
                            toolAudit,
                            login));
                });

        Flux<AgentChatStreamEventVO> result = includeStarted && started != null
                ? Flux.concat(Flux.just(started), events)
                : events;
        return result.doFinally(signal -> {
            if (signal == SignalType.CANCEL && finalized.compareAndSet(false, true)) {
                if (waitingApproval.compareAndSet(true, false)) {
                    approvalRegistry.remove(
                            session.getTenantId(), session.getUserId(), session.getId());
                }
                withLoginContext(login, () -> {
                    updateRunFailure(
                            run,
                            AgentConstant.AGENT_RUN_STATUS_CANCELLED,
                            "RUN_CANCELLED",
                            "会话请求已取消");
                    toolAudit.finishPending(
                            AgentConstant.AGENT_TOOL_CALL_STATUS_CANCELLED,
                            "TOOL_CALL_CANCELLED",
                            "会话请求已取消");
                    return null;
                });
            }
            if (!waitingApproval.get() || signal == SignalType.CANCEL) {
                agent.close();
            }
        });
    }

    private void expireApproval(PendingApproval pending) {
        withLoginContext(pending.login(), () -> {
            if (pending.finalized().compareAndSet(false, true)) {
                pending.auditRecorder().finishPending(
                        AgentConstant.AGENT_TOOL_CALL_STATUS_EXPIRED,
                        "APPROVAL_EXPIRED",
                        "工具确认已过期");
                updateRunFailure(
                        pending.run(),
                        AgentConstant.AGENT_RUN_STATUS_INTERRUPTED,
                        "APPROVAL_EXPIRED",
                        "工具确认已过期，运行已中断");
            }
            pending.agent().close();
            return null;
        });
    }

    private static Duration remainingApprovalTime(PendingApproval pending) {
        Duration remaining = Duration.between(LocalDateTime.now(), pending.expiresAt());
        return remaining.isNegative() || remaining.isZero()
                ? Duration.ofMillis(1)
                : remaining;
    }

    private AgentSession requireOwnedRunningSession(Long sessionId, Long userId) {
        AgentSession session = sessionService.getById(sessionId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new SysException("会话不存在或无权访问");
        }
        if (!AgentConstant.AGENT_SESSION_STATUS_RUNNING.equals(session.getStatus())) {
            throw new SysException("会话已结束或已归档，不能继续发送消息");
        }
        return session;
    }

    private Flux<AgentChatStreamEventVO> failureFlux(
            AgentSession session,
            AgentRun run,
            String replyId,
            String errorCode,
            String errorMessage,
            LoginVal login) {
        AgentChatStreamEventVO started = AgentChatStreamEventVO.of(
                "run.started", session.getId(), run.getId(), "开始处理消息");
        AgentChatStreamEventVO failed = failRun(
                session,
                run,
                replyId,
                errorCode,
                errorMessage,
                new AtomicBoolean(),
                null,
                login);
        return Flux.just(started, failed);
    }

    private AgentRun createRun(AgentSession session, AgentVersion version) {
        LocalDateTime now = LocalDateTime.now();
        AgentRun run = new AgentRun();
        run.setUserId(session.getUserId());
        run.setSessionId(session.getId());
        run.setRequestId(StringUtils.defaultIfBlank(
                UserContext.getTraceId(), UUID.randomUUID().toString()));
        run.setAgentId(session.getAgentId());
        run.setAgentVersionId(session.getAgentVersionId());
        run.setModelConfigId(version.getModelConfigId());
        run.setModelName(version.getModelName());
        run.setStatus(AgentConstant.AGENT_RUN_STATUS_RUNNING);
        run.setStartedAt(now);
        fillCreateAudit(run, session.getTenantId(), session.getUserId(), now);
        if (runMapper.insert(run) != 1) {
            throw new SysException("创建Agent运行记录失败");
        }
        return run;
    }

    private Long saveUserMessage(
            AgentSession session, AgentRun run, int sequenceNo, String content) {
        AgentMessage message = new AgentMessage();
        message.setUserId(session.getUserId());
        message.setSessionId(session.getId());
        message.setRunId(run.getId());
        message.setSequenceNo(sequenceNo);
        message.setMessageRole(AgentConstant.AGENT_MESSAGE_ROLE_USER);
        message.setContentFormat(AgentConstant.AGENT_MESSAGE_FORMAT_TEXT);
        message.setContent(content);
        fillCreateAudit(message, session.getTenantId(), session.getUserId(), LocalDateTime.now());
        if (messageMapper.insert(message) != 1) {
            throw new SysException("保存用户消息失败");
        }
        return message.getId();
    }

    private List<AgentMessage> loadHistory(Long sessionId, Long userId) {
        List<AgentMessage> history = messageMapper.selectList(
                new LambdaQueryWrapper<AgentMessage>()
                        .eq(AgentMessage::getSessionId, sessionId)
                        .eq(AgentMessage::getUserId, userId)
                        .orderByDesc(AgentMessage::getSequenceNo)
                        .last("LIMIT " + HISTORY_MESSAGE_LIMIT));
        return history == null ? List.of() : history;
    }

    /**
     * 解析当前 Agent 版本绑定的 MCP 工具，并携带当前用户 Token 交给 RuntimeFactory。
     */
    private McpRuntimeTools mcpRuntimeTools(Long versionId, LoginVal login) {
        List<McpToolSpec> mcpTools = versionToolService.list(
                        new LambdaQueryWrapper<AgentVersionTool>()
                                .eq(AgentVersionTool::getAgentVersionId, versionId)
                                .eq(AgentVersionTool::getToolSource, AgentConstant.AGENT_TOOL_SOURCE_MCP)
                                .orderByAsc(AgentVersionTool::getToolCode))
                .stream()
                .map(tool -> new McpToolSpec(
                        tool.getToolId(),
                        tool.getToolCode(),
                        tool.getToolName(),
                        tool.getExecutionMode()))
                .toList();
        return new McpRuntimeTools(login.getToken(), login.getClientId(), mcpTools);
    }

    private List<Object> builtInTools(
            AgentSession session, Long userId, LoginVal login, Long messageId) {
        if (session.getProjectId() == null) {
            return List.of();
        }
        return List.of(new ProjectContextProposalTool(
                projectContextService,
                session.getProjectId(),
                userId,
                session.getAgentId(),
                session.getId(),
                messageId,
                login));
    }

    /**
     * 构建 AgentScope 请求上下文。
     *
     * <p>userId 使用 tenantId:userId，项目会话额外注入可信 project_id；这些值
     * 不来自模型参数。</p>
     */
    private static RuntimeContext buildRuntimeContext(
            AgentSession session, Long userId, AgentRun run) {
        RuntimeContext.Builder builder = RuntimeContext.builder()
                .userId(session.getTenantId() + ":" + userId)
                .sessionId(String.valueOf(session.getId()))
                .put("tenant_id", session.getTenantId())
                .put("app_user_id", String.valueOf(userId))
                .put("request_id", run.getRequestId());
        if (session.getProjectId() != null) {
            builder.put("project_id", String.valueOf(session.getProjectId()));
        }
        return builder.build();
    }

    private List<Msg> buildMessages(List<AgentMessage> historyDesc, String content) {
        List<AgentMessage> ordered = new ArrayList<>(historyDesc == null ? List.of() : historyDesc);
        Collections.reverse(ordered);
        List<Msg> messages = new ArrayList<>(ordered.size() + 1);
        for (AgentMessage message : ordered) {
            if (StringUtils.isBlank(message.getContent())) {
                continue;
            }
            if (AgentConstant.AGENT_MESSAGE_ROLE_USER.equals(message.getMessageRole())) {
                messages.add(new UserMessage(message.getContent()));
            } else if (AgentConstant.AGENT_MESSAGE_ROLE_ASSISTANT.equals(message.getMessageRole())) {
                messages.add(new AssistantMessage(message.getContent()));
            }
        }
        messages.add(new UserMessage(content));
        return messages;
    }

    private void updateSessionLastMessage(
            AgentSession session, LocalDateTime time, String title) {
        session.setLastMessageAt(time);
        if (StringUtils.isNotBlank(title)) {
            session.setTitle(title);
        }
        session.setUpdateUid(session.getUserId());
        session.setUpdateTime(time);
        sessionService.updateById(session);
    }

    /**
     * 完成 Run：保存助手消息、回复 ID、耗时、Token 和会话最近消息时间。
     */
    private AgentChatStreamEventVO completeRun(
            AgentSession session,
            AgentRun run,
            String replyId,
            String assistantContent,
            AtomicBoolean finalized,
            AgentToolCallAuditRecorder toolAudit,
            LoginVal login) {
        if (StringUtils.isBlank(assistantContent)) {
            throw new SysException("模型未返回文本内容");
        }
        if (!finalized.compareAndSet(false, true)) {
            throw new SysException("Agent运行已结束");
        }
        try {
            return withLoginContext(login, () -> {
                toolAudit.finishPending(
                        AgentConstant.AGENT_TOOL_CALL_STATUS_FAILED,
                        "TOOL_RESULT_MISSING",
                        "工具调用未返回结果");
                LocalDateTime now = LocalDateTime.now();
                AgentMessage message = new AgentMessage();
                message.setUserId(session.getUserId());
                message.setSessionId(session.getId());
                message.setRunId(run.getId());
                message.setAgentReplyId(replyId);
                message.setSequenceNo(nextAssistantSequence(session.getId(), session.getUserId()));
                message.setMessageRole(AgentConstant.AGENT_MESSAGE_ROLE_ASSISTANT);
                message.setContentFormat(AgentConstant.AGENT_MESSAGE_FORMAT_MARKDOWN);
                message.setContent(assistantContent);
                fillCreateAudit(message, session.getTenantId(), session.getUserId(), now);
                if (messageMapper.insert(message) != 1) {
                    throw new SysException("保存助手消息失败");
                }

                run.setAgentReplyId(replyId);
                run.setStatus(AgentConstant.AGENT_RUN_STATUS_SUCCESS);
                run.setDurationMs(durationMs(run.getStartedAt(), now));
                run.setFinishedAt(now);
                run.setUpdateUid(session.getUserId());
                run.setUpdateTime(now);
                runMapper.updateById(run);
                updateSessionLastMessage(session, now, null);
                return AgentChatStreamEventVO.of(
                        "run.completed", session.getId(), run.getId(), "消息处理完成");
            });
        } catch (RuntimeException e) {
            finalized.set(false);
            throw e;
        }
    }

    /**
     * 将运行标记为失败并关闭待确认工具；原子终态标记保证只写一次最终状态。
     */
    private AgentChatStreamEventVO failRun(
            AgentSession session,
            AgentRun run,
            String replyId,
            String errorCode,
            String errorMessage,
            AtomicBoolean finalized,
            AgentToolCallAuditRecorder toolAudit,
            LoginVal login) {
        if (finalized.compareAndSet(false, true)) {
            run.setAgentReplyId(replyId);
            withLoginContext(login, () -> {
                if (toolAudit != null) {
                    toolAudit.finishPending(
                            AgentConstant.AGENT_TOOL_CALL_STATUS_FAILED,
                            "TOOL_CALL_FAILED",
                            errorMessage);
                }
                updateRunFailure(run, AgentConstant.AGENT_RUN_STATUS_FAILED, errorCode, errorMessage);
                return null;
            });
        }
        return AgentChatStreamEventVO.of(
                "run.failed", session.getId(), run.getId(), errorMessage);
    }

    private void updateRunFailure(AgentRun run, Integer status, String errorCode, String errorMessage) {
        LocalDateTime now = LocalDateTime.now();
        run.setStatus(status);
        run.setErrorCode(errorCode);
        run.setErrorMessage(StringUtils.abbreviate(errorMessage, 500));
        run.setDurationMs(durationMs(run.getStartedAt(), now));
        run.setFinishedAt(now);
        run.setUpdateUid(run.getUserId());
        run.setUpdateTime(now);
        try {
            runMapper.updateById(run);
        } catch (Exception e) {
            log.error("更新Agent运行失败状态异常, runId={}, errorType={}",
                    run.getId(), e.getClass().getSimpleName());
        }
    }

    private int nextAssistantSequence(Long sessionId, Long userId) {
        AgentMessage latest = messageMapper.selectOne(
                new LambdaQueryWrapper<AgentMessage>()
                        .eq(AgentMessage::getSessionId, sessionId)
                        .eq(AgentMessage::getUserId, userId)
                        .orderByDesc(AgentMessage::getSequenceNo)
                        .last("LIMIT 1"));
        return latest == null || latest.getSequenceNo() == null
                ? 1
                : latest.getSequenceNo() + 1;
    }

    private String validateModelConfig(AgentVersion version, AgentModelConfig config) {
        if (config == null) {
            return "模型接入配置不存在";
        }
        if (!AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED.equals(config.getStatus())) {
            return "模型接入配置已停用";
        }
        if (config.getCredentialExpiresAt() != null
                && !config.getCredentialExpiresAt().isAfter(LocalDateTime.now())) {
            return "模型凭证已过期";
        }
        if (!Objects.equals(AgentConstant.MODEL_PROTOCOL_OPENAI_COMPATIBLE, config.getProtocol())) {
            return "模型接入协议不支持";
        }
        if (config.getAllowedModels() == null
                || !config.getAllowedModels().contains(version.getModelName())) {
            return "Agent绑定模型不在模型配置允许列表中";
        }
        if (StringUtils.isAnyBlank(
                config.getBaseUrl(), config.getCredentialCipher(), config.getConfigCode())) {
            return "模型接入配置不完整";
        }
        return null;
    }

    private static void captureEvent(
            AgentEvent event, AtomicReference<String> replyId, StringBuilder content) {
        if (event instanceof TextBlockDeltaEvent delta) {
            replyId.set(delta.getReplyId());
            if (delta.getDelta() != null) {
                content.append(delta.getDelta());
            }
        } else if (event instanceof AgentStartEvent start) {
            replyId.set(start.getReplyId());
        } else if (event instanceof AgentEndEvent end) {
            if (StringUtils.isNotBlank(end.getReplyId())) {
                replyId.set(end.getReplyId());
            }
        } else if (event instanceof RequireUserConfirmEvent confirm) {
            if (StringUtils.isNotBlank(confirm.getReplyId())) {
                replyId.set(confirm.getReplyId());
            }
        }
    }

    /**
     * 累加一次模型调用产生的 Token。
     *
     * <p>一个 Run 可能有多次模型调用；使用饱和加法写入运行对象，失败和取消路径
     * 也会保存已经产生的部分用量。</p>
     */
    private static void captureTokenUsage(
            AgentEvent event,
            AgentRun run,
            AtomicInteger inputTokens,
            AtomicInteger outputTokens) {
        if (!(event instanceof ModelCallEndEvent end) || end.getUsage() == null) {
            return;
        }
        int nextInput = addTokenCount(inputTokens.get(), end.getUsage().getInputTokens());
        int nextOutput = addTokenCount(outputTokens.get(), end.getUsage().getOutputTokens());
        inputTokens.set(nextInput);
        outputTokens.set(nextOutput);
        run.setInputTokens(nextInput);
        run.setOutputTokens(nextOutput);
    }

    private void persistRunTokenUsage(AgentRun run, LoginVal login) {
        if (run.getInputTokens() == null && run.getOutputTokens() == null) {
            return;
        }
        withLoginContext(login, () -> {
            try {
                runMapper.updateById(run);
            } catch (Exception e) {
                log.warn("保存Agent运行Token用量失败, runId={}, errorType={}",
                        run.getId(), e.getClass().getSimpleName());
            }
            return null;
        });
    }

    private static int tokenValue(Integer value) {
        return value == null ? 0 : Math.max(value, 0);
    }

    private static int addTokenCount(int current, int delta) {
        long total = (long) current + Math.max(delta, 0);
        return total > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) total;
    }

    /**
     * 从首条用户消息压缩生成会话标题，最多保留 40 个字符。
     */
    private static String buildSessionTitle(String content) {
        String normalized = StringUtils.normalizeSpace(
                StringUtils.defaultString(content).replaceAll("[\\p{Cntrl}]+", " "));
        return StringUtils.isBlank(normalized)
                ? "新会话"
                : StringUtils.abbreviate(normalized, 40);
    }

    private static AgentChatStreamEventVO mapEvent(
            AgentEvent event, Long sessionId, Long runId) {
        AgentChatStreamEventVO result;
        if (event instanceof TextBlockDeltaEvent delta) {
            result = AgentChatStreamEventVO.of(
                    "message.delta", sessionId, runId, null);
            result.setReplyId(delta.getReplyId());
            result.setDelta(delta.getDelta());
            return result;
        }
        if (event instanceof AgentStartEvent start) {
            result = AgentChatStreamEventVO.of(
                    "agent.started", sessionId, runId, "Agent开始生成回复");
            result.setReplyId(start.getReplyId());
            return result;
        }
        if (event instanceof AgentEndEvent end) {
            result = AgentChatStreamEventVO.of(
                    "agent.completed", sessionId, runId, "Agent回复生成完成");
            result.setReplyId(end.getReplyId());
            return result;
        }
        if (event instanceof ToolCallStartEvent tool) {
            result = AgentChatStreamEventVO.of(
                    "tool.started", sessionId, runId, "开始调用工具");
            result.setReplyId(tool.getReplyId());
            result.setToolCallId(tool.getToolCallId());
            result.setToolName(tool.getToolCallName());
            return result;
        }
        if (event instanceof ToolResultEndEvent tool) {
            result = AgentChatStreamEventVO.of(
                    "tool.completed", sessionId, runId, "工具调用完成");
            result.setReplyId(tool.getReplyId());
            result.setToolCallId(tool.getToolCallId());
            result.setToolState(tool.getState().name());
            return result;
        }
        return AgentChatStreamEventVO.of(
                "agent.event", sessionId, runId, event.getType().name());
    }

    private static void fillCreateAudit(
            TenantEntity entity, String tenantId, Long userId, LocalDateTime now) {
        entity.setTenantId(tenantId);
        fillBaseAudit(entity, userId, now);
    }

    private static void fillBaseAudit(BaseEntity entity, Long userId, LocalDateTime now) {
        entity.setCreateUid(userId);
        entity.setCreateTime(now);
        entity.setUpdateUid(userId);
        entity.setUpdateTime(now);
        entity.setDeleteFlag((byte) 0);
        entity.setDeleteTime(BaseEntity.NOT_DELETED_TIME);
    }

    private static int durationMs(LocalDateTime startedAt, LocalDateTime finishedAt) {
        if (startedAt == null || finishedAt == null) {
            return 0;
        }
        long value = Duration.between(startedAt, finishedAt).toMillis();
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) value;
    }

    private static Long currentUserId() {
        try {
            return Long.valueOf(UserContext.getUserId());
        } catch (Exception e) {
            throw new SysException("无法获取当前用户");
        }
    }

    private static LoginVal copyLoginContext() {
        LoginVal source = UserContext.get();
        if (source == null || StringUtils.isAnyBlank(source.getUserId(), source.getTenantId())) {
            throw new SysException("无法获取当前登录上下文");
        }
        LoginVal copy = new LoginVal();
        copy.setUserId(source.getUserId());
        copy.setUserName(source.getUserName());
        copy.setTenantId(source.getTenantId());
        copy.setClientId(source.getClientId());
        copy.setProjectId(source.getProjectId());
        copy.setToken(source.getToken());
        copy.setTraceId(source.getTraceId());
        return copy;
    }

    private static <T> T withLoginContext(LoginVal login, Supplier<T> action) {
        UserContext.set(login);
        try {
            return action.get();
        } finally {
            UserContext.clear();
        }
    }
}
