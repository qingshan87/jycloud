package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentApprovalDTO;
import com.jycloud.api.agent.dto.AgentRuntimeConfigDTO;
import com.jycloud.api.agent.entity.AgentMessage;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentRun;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.entity.AgentToolCall;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.entity.AgentVersionTool;
import com.jycloud.api.agent.vo.AgentChatStreamEventVO;
import com.jycloud.service.agent.repository.mapper.AgentModelConfigMapper;
import com.jycloud.service.agent.repository.mapper.AgentMessageMapper;
import com.jycloud.service.agent.repository.mapper.AgentRunMapper;
import com.jycloud.service.agent.repository.mapper.AgentToolCallMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.service.AgentAccessGrantService;
import com.jycloud.service.agent.service.AgentProjectContextService;
import com.jycloud.service.agent.service.AgentSessionService;
import com.jycloud.service.agent.service.AgentVersionToolService;
import com.jycloud.service.agent.support.AgentModelCredentialCipher;
import com.jycloud.service.agent.support.AgentPendingApprovalRegistry;
import com.jycloud.service.agent.support.AgentPendingApprovalRegistry.PendingApproval;
import com.jycloud.service.agent.support.AgentRuntimeFactory;
import com.jycloud.service.agent.support.AgentSessionLockManager;
import com.jycloud.service.agent.support.AgentToolCallParameterCipher;
import com.jycloud.service.agent.support.ProjectContextProposalTool;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.event.AgentEndEvent;
import io.agentscope.core.event.AgentEvent;
import io.agentscope.core.event.AgentStartEvent;
import io.agentscope.core.event.ModelCallEndEvent;
import io.agentscope.core.event.RequireUserConfirmEvent;
import io.agentscope.core.event.TextBlockDeltaEvent;
import io.agentscope.core.event.ToolCallDeltaEvent;
import io.agentscope.core.event.ToolCallEndEvent;
import io.agentscope.core.event.ToolCallStartEvent;
import io.agentscope.core.event.ToolResultEndEvent;
import io.agentscope.core.event.ToolResultTextDeltaEvent;
import io.agentscope.core.message.ToolResultState;
import io.agentscope.core.message.ToolUseBlock;
import io.agentscope.core.message.Msg;
import io.agentscope.core.model.ChatUsage;
import io.agentscope.core.state.AgentStateStore;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Agent 流式消息运行测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentChatRuntimeServiceImplTest {

    private static final Long USER_ID = 9L;
    private static final Long SESSION_ID = 4001L;
    private static final Long AGENT_ID = 2001L;
    private static final Long VERSION_ID = 3001L;
    private static final Long MODEL_CONFIG_ID = 1001L;
    private static final Long RUN_ID = 5001L;

    @Mock
    private AgentAccessGrantService accessGrantService;
    @Mock
    private AgentSessionService sessionService;
    @Mock
    private AgentVersionMapper versionMapper;
    @Mock
    private AgentModelConfigMapper modelConfigMapper;
    @Mock
    private AgentMessageMapper messageMapper;
    @Mock
    private AgentRunMapper runMapper;
    @Mock
    private AgentToolCallMapper toolCallMapper;
    @Mock
    private AgentModelCredentialCipher credentialCipher;
    @Mock
    private AgentRuntimeFactory runtimeFactory;
    @Mock
    private AgentVersionToolService versionToolService;
    @Mock
    private AgentToolCallParameterCipher toolParameterCipher;
    @Mock
    private AgentPendingApprovalRegistry approvalRegistry;
    @Mock
    private AgentStateStore agentStateStore;
    @Mock
    private AgentSessionLockManager sessionLockManager;
    @Mock
    private AgentSessionLockManager.LockHandle lockHandle;
    @Mock
    private AgentProjectContextService projectContextService;
    @Mock
    private ReActAgent agent;

    private AgentChatRuntimeServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AgentChatRuntimeServiceImpl(
                accessGrantService,
                sessionService,
                versionMapper,
                modelConfigMapper,
                messageMapper,
                runMapper,
                toolCallMapper,
                credentialCipher,
                runtimeFactory,
                versionToolService,
                toolParameterCipher,
                approvalRegistry,
                agentStateStore,
                sessionLockManager,
                projectContextService);
        lenient().when(sessionLockManager.lock(anyString(), any(Long.class), any(Long.class)))
                .thenReturn(lockHandle);
        LoginVal login = new LoginVal();
        login.setUserId(String.valueOf(USER_ID));
        login.setTenantId("000001");
        login.setTraceId("request-1");
        UserContext.set(login);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldStreamReplyAndPersistMessagesAndRun() {
        when(sessionService.getById(SESSION_ID)).thenReturn(session());
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(modelConfig());
        when(messageMapper.selectList(any())).thenReturn(List.of());
        when(runMapper.insert(any(AgentRun.class))).thenAnswer(invocation -> {
            AgentRun run = invocation.getArgument(0);
            run.setId(RUN_ID);
            return 1;
        });
        when(messageMapper.insert(any(AgentMessage.class))).thenReturn(1);
        when(credentialCipher.decrypt(anyString(), anyString(), anyString())).thenReturn("test-key");
        when(versionToolService.list(any(Wrapper.class))).thenReturn(List.of());
        when(runtimeFactory.build(
                any(AgentVersion.class),
                anyString(),
                anyString(),
                any(AgentRuntimeFactory.McpRuntimeTools.class),
                anyList())).thenReturn(agent);
        when(agent.streamEvents(any(List.class), any(RuntimeContext.class))).thenReturn(Flux.just(
                new AgentStartEvent("session-1", "reply-1", "agent"),
                new TextBlockDeltaEvent("reply-1", "block-1", "你好，我是"),
                new TextBlockDeltaEvent("reply-1", "block-1", "销售助手。"),
                new AgentEndEvent("reply-1")));

        List<AgentChatStreamEventVO> events = service.streamMessage(SESSION_ID, "查询本月销售额")
                .collectList()
                .block();

        assertThat(events).extracting(AgentChatStreamEventVO::getType)
                .containsExactly(
                        "run.started",
                        "agent.started",
                        "message.delta",
                        "message.delta",
                        "agent.completed",
                        "run.completed");
        assertThat(events.stream()
                .filter(event -> "message.delta".equals(event.getType()))
                .map(AgentChatStreamEventVO::getDelta)
                .toList()).containsExactly("你好，我是", "销售助手。");

        ArgumentCaptor<AgentMessage> messageCaptor = ArgumentCaptor.forClass(AgentMessage.class);
        verify(messageMapper, org.mockito.Mockito.times(2)).insert(messageCaptor.capture());
        assertThat(messageCaptor.getAllValues().get(1).getContent())
                .isEqualTo("你好，我是销售助手。");
        assertThat(messageCaptor.getAllValues().get(1).getMessageRole())
                .isEqualTo(AgentConstant.AGENT_MESSAGE_ROLE_ASSISTANT);
        ArgumentCaptor<AgentSession> sessionCaptor =
                ArgumentCaptor.forClass(AgentSession.class);
        verify(sessionService, atLeast(1)).updateById(sessionCaptor.capture());
        assertThat(sessionCaptor.getAllValues().getFirst().getTitle())
                .isEqualTo("查询本月销售额");
        verify(projectContextService, never()).buildSnapshot(any(), any(), any());
    }

    @Test
    void shouldNotReplaceTitleAfterFirstUserMessage() {
        AgentSession existingSession = session();
        existingSession.setTitle("用户自定义会话");
        when(sessionService.getById(SESSION_ID)).thenReturn(existingSession);
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(modelConfig());
        when(messageMapper.selectList(any())).thenReturn(List.of(previousUserMessage()));
        when(messageMapper.selectOne(any())).thenReturn(userMessage());
        when(runMapper.insert(any(AgentRun.class))).thenAnswer(invocation -> {
            AgentRun run = invocation.getArgument(0);
            run.setId(RUN_ID);
            return 1;
        });
        when(messageMapper.insert(any(AgentMessage.class))).thenReturn(1);
        when(credentialCipher.decrypt(anyString(), anyString(), anyString())).thenReturn("test-key");
        when(versionToolService.list(any(Wrapper.class))).thenReturn(List.of());
        when(runtimeFactory.build(
                any(AgentVersion.class),
                anyString(),
                anyString(),
                any(AgentRuntimeFactory.McpRuntimeTools.class),
                anyList())).thenReturn(agent);
        when(agent.streamEvents(anyList(), any(RuntimeContext.class))).thenReturn(Flux.just(
                new TextBlockDeltaEvent("reply-1", "block-1", "继续处理。"),
                new AgentEndEvent("reply-1")));

        service.streamMessage(SESSION_ID, "第二条消息").collectList().block();

        ArgumentCaptor<AgentSession> captor = ArgumentCaptor.forClass(AgentSession.class);
        verify(sessionService, atLeast(1)).updateById(captor.capture());
        assertThat(captor.getAllValues().getFirst().getTitle())
                .isEqualTo("用户自定义会话");
    }

    @Test
    void shouldPersistToolCallAuditTrace() {
        when(sessionService.getById(SESSION_ID)).thenReturn(session());
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(modelConfig());
        when(messageMapper.selectList(any())).thenReturn(List.of());
        when(messageMapper.selectOne(any())).thenReturn(userMessage());
        when(runMapper.insert(any(AgentRun.class))).thenAnswer(invocation -> {
            AgentRun run = invocation.getArgument(0);
            run.setId(RUN_ID);
            return 1;
        });
        when(messageMapper.insert(any(AgentMessage.class))).thenReturn(1);
        when(toolCallMapper.insert(any(AgentToolCall.class))).thenAnswer(invocation -> {
            AgentToolCall toolCall = invocation.getArgument(0);
            toolCall.setId(6001L);
            return 1;
        });
        when(toolCallMapper.updateById(any(AgentToolCall.class))).thenReturn(1);
        when(credentialCipher.decrypt(anyString(), anyString(), anyString())).thenReturn("test-key");
        when(versionToolService.list(any(Wrapper.class))).thenReturn(List.of(toolBinding()));
        when(runtimeFactory.build(
                any(AgentVersion.class),
                anyString(),
                anyString(),
                any(AgentRuntimeFactory.McpRuntimeTools.class),
                anyList())).thenReturn(agent);
        when(agent.streamEvents(any(List.class), any(RuntimeContext.class))).thenReturn(Flux.just(
                new AgentStartEvent("session-1", "reply-1", "agent"),
                new ToolCallStartEvent("reply-1", "tool-call-1", "jy_user_get_by_id"),
                new ToolCallDeltaEvent("reply-1", "tool-call-1", "jy_user_get_by_id", "{\"id\":"),
                new ToolCallDeltaEvent("reply-1", "tool-call-1", "jy_user_get_by_id", "1}"),
                new ToolCallEndEvent("reply-1", "tool-call-1", "jy_user_get_by_id"),
                new ToolResultTextDeltaEvent(
                        "reply-1", "tool-call-1", "jy_user_get_by_id",
                        "{\"id\":1,\"name\":\"admin\"}"),
                new ToolResultEndEvent(
                        "reply-1", "tool-call-1", "jy_user_get_by_id", ToolResultState.SUCCESS),
                new TextBlockDeltaEvent("reply-1", "block-1", "查询完成。"),
                new AgentEndEvent("reply-1")));

        List<AgentChatStreamEventVO> events = service.streamMessage(SESSION_ID, "查询 id=1 的用户")
                .collectList()
                .block();

        assertThat(events).extracting(AgentChatStreamEventVO::getType)
                .contains("tool.started", "tool.completed", "run.completed");
        ArgumentCaptor<AgentToolCall> toolCallCaptor =
                ArgumentCaptor.forClass(AgentToolCall.class);
        verify(toolCallMapper).insert(toolCallCaptor.capture());
        AgentToolCall inserted = toolCallCaptor.getValue();
        assertThat(inserted.getAgentToolCallId()).isEqualTo("tool-call-1");
        assertThat(inserted.getToolCode()).isEqualTo("jy_user_get_by_id");
        assertThat(inserted.getArgsSummary()).contains("\"id\":1");
        assertThat(inserted.getStatus()).isEqualTo(AgentConstant.AGENT_TOOL_CALL_STATUS_SUCCESS);
        assertThat(inserted.getResultSummary()).contains("\"name\":\"admin\"");
    }

    @Test
    void shouldAccumulateTokenUsageAcrossModelCalls() {
        when(sessionService.getById(SESSION_ID)).thenReturn(session());
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(modelConfig());
        when(messageMapper.selectList(any())).thenReturn(List.of());
        when(messageMapper.selectOne(any())).thenReturn(userMessage());
        when(runMapper.insert(any(AgentRun.class))).thenAnswer(invocation -> {
            AgentRun run = invocation.getArgument(0);
            run.setId(RUN_ID);
            return 1;
        });
        when(messageMapper.insert(any(AgentMessage.class))).thenReturn(1);
        when(credentialCipher.decrypt(anyString(), anyString(), anyString())).thenReturn("test-key");
        when(versionToolService.list(any(Wrapper.class))).thenReturn(List.of());
        when(runtimeFactory.build(
                any(AgentVersion.class),
                anyString(),
                anyString(),
                any(AgentRuntimeFactory.McpRuntimeTools.class),
                anyList())).thenReturn(agent);
        when(agent.streamEvents(anyList(), any(RuntimeContext.class))).thenReturn(Flux.just(
                new AgentStartEvent("session-1", "reply-1", "agent"),
                new ModelCallEndEvent("reply-1", new ChatUsage(120, 30, 0.8)),
                new ModelCallEndEvent("reply-1", new ChatUsage(80, 20, 0.5)),
                new TextBlockDeltaEvent("reply-1", "block-1", "处理完成。"),
                new AgentEndEvent("reply-1")));

        service.streamMessage(SESSION_ID, "查询数据").collectList().block();

        ArgumentCaptor<AgentRun> runCaptor = ArgumentCaptor.forClass(AgentRun.class);
        verify(runMapper).insert(runCaptor.capture());
        assertThat(runCaptor.getValue().getInputTokens()).isEqualTo(200);
        assertThat(runCaptor.getValue().getOutputTokens()).isEqualTo(50);
    }

    @Test
    void shouldPersistPartialTokenUsageWhenRunFails() {
        when(sessionService.getById(SESSION_ID)).thenReturn(session());
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(modelConfig());
        when(messageMapper.selectList(any())).thenReturn(List.of());
        when(runMapper.insert(any(AgentRun.class))).thenAnswer(invocation -> {
            AgentRun run = invocation.getArgument(0);
            run.setId(RUN_ID);
            return 1;
        });
        when(messageMapper.insert(any(AgentMessage.class))).thenReturn(1);
        when(credentialCipher.decrypt(anyString(), anyString(), anyString())).thenReturn("test-key");
        when(versionToolService.list(any(Wrapper.class))).thenReturn(List.of());
        when(runtimeFactory.build(
                any(AgentVersion.class),
                anyString(),
                anyString(),
                any(AgentRuntimeFactory.McpRuntimeTools.class),
                anyList())).thenReturn(agent);
        when(agent.streamEvents(anyList(), any(RuntimeContext.class))).thenReturn(
                Flux.concat(
                        Flux.just(new ModelCallEndEvent(
                                "reply-1", new ChatUsage(75, 15, 0.4))),
                        Flux.error(new IllegalStateException("model failed"))));

        service.streamMessage(SESSION_ID, "查询数据").collectList().block();

        ArgumentCaptor<AgentRun> runCaptor = ArgumentCaptor.forClass(AgentRun.class);
        verify(runMapper).insert(runCaptor.capture());
        assertThat(runCaptor.getValue().getInputTokens()).isEqualTo(75);
        assertThat(runCaptor.getValue().getOutputTokens()).isEqualTo(15);
    }

    @Test
    void shouldInjectProjectContextAndRegisterProjectProposalTool() {
        AgentSession projectSession = session();
        projectSession.setProjectId(9001L);
        when(sessionService.getById(SESSION_ID)).thenReturn(projectSession);
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(modelConfig());
        when(messageMapper.selectList(any())).thenReturn(List.of());
        when(messageMapper.selectOne(any())).thenReturn(userMessage());
        when(runMapper.insert(any(AgentRun.class))).thenAnswer(invocation -> {
            AgentRun run = invocation.getArgument(0);
            run.setId(RUN_ID);
            return 1;
        });
        when(messageMapper.insert(any(AgentMessage.class))).thenReturn(1);
        when(credentialCipher.decrypt(anyString(), anyString(), anyString())).thenReturn("test-key");
        when(versionToolService.list(any(Wrapper.class))).thenReturn(List.of());
        when(projectContextService.buildSnapshot(9001L, USER_ID, "继续整理项目方案"))
                .thenReturn(new AgentProjectContextService.ProjectContextSnapshot(
                        "【项目上下文】客户偏好简洁方案", List.of(11L)));
        when(runtimeFactory.build(
                any(AgentVersion.class),
                anyString(),
                anyString(),
                any(AgentRuntimeFactory.McpRuntimeTools.class),
                anyList())).thenReturn(agent);
        when(agent.streamEvents(anyList(), any(RuntimeContext.class))).thenReturn(Flux.just(
                new TextBlockDeltaEvent("reply-1", "block-1", "已继续处理。"),
                new AgentEndEvent("reply-1")));

        service.streamMessage(SESSION_ID, "继续整理项目方案").collectList().block();

        ArgumentCaptor<List> messageCaptor = ArgumentCaptor.forClass(List.class);
        verify(agent).streamEvents(messageCaptor.capture(), any(RuntimeContext.class));
        List<Msg> messages = messageCaptor.getValue();
        assertThat(messages).hasSize(2);
        assertThat(messages.get(0).getTextContent()).contains("客户偏好简洁方案");
        assertThat(messages.get(1).getTextContent()).isEqualTo("继续整理项目方案");

        ArgumentCaptor<List> builtInToolCaptor = ArgumentCaptor.forClass(List.class);
        verify(runtimeFactory).build(
                any(AgentVersion.class),
                anyString(),
                anyString(),
                any(AgentRuntimeFactory.McpRuntimeTools.class),
                builtInToolCaptor.capture());
        assertThat(builtInToolCaptor.getValue())
                .singleElement()
                .isInstanceOf(ProjectContextProposalTool.class);

        ArgumentCaptor<AgentRun> runCaptor = ArgumentCaptor.forClass(AgentRun.class);
        verify(runMapper).insert(runCaptor.capture());
        assertThat(runCaptor.getValue().getGenerateReason())
                .isEqualTo("project_context_ids=[11]");
        verify(agentStateStore).delete("000001:" + USER_ID, String.valueOf(SESSION_ID));
    }

    @Test
    void shouldPauseForApprovalAndResumeSameRun() {
        when(sessionService.getById(SESSION_ID)).thenReturn(session());
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(modelConfig());
        when(messageMapper.selectList(any())).thenReturn(List.of());
        when(messageMapper.selectOne(any())).thenReturn(userMessage());
        when(runMapper.insert(any(AgentRun.class))).thenAnswer(invocation -> {
            AgentRun run = invocation.getArgument(0);
            run.setId(RUN_ID);
            return 1;
        });
        when(messageMapper.insert(any(AgentMessage.class))).thenReturn(1);
        when(toolCallMapper.insert(any(AgentToolCall.class))).thenAnswer(invocation -> {
            AgentToolCall toolCall = invocation.getArgument(0);
            toolCall.setId(6001L);
            return 1;
        });
        when(toolCallMapper.updateById(any(AgentToolCall.class))).thenReturn(1);
        when(credentialCipher.decrypt(anyString(), anyString(), anyString())).thenReturn("test-key");
        when(toolParameterCipher.encrypt(anyString(), anyString(), anyString())).thenReturn("cipher");
        AgentVersionTool binding = toolBinding();
        binding.setExecutionMode(AgentConstant.AGENT_TOOL_EXECUTION_CONFIRM);
        when(versionToolService.list(any(Wrapper.class))).thenReturn(List.of(binding));
        when(runtimeFactory.build(
                any(AgentVersion.class),
                anyString(),
                anyString(),
                any(AgentRuntimeFactory.McpRuntimeTools.class),
                anyList())).thenReturn(agent);

        ToolUseBlock toolCall = new ToolUseBlock(
                "tool-call-1",
                "jy_user_get_by_id",
                Map.of("id", 1));
        Flux<AgentEvent> firstRun = Flux.just(
                new AgentStartEvent("session-1", "reply-1", "agent"),
                new ToolCallStartEvent("reply-1", "tool-call-1", "jy_user_get_by_id"),
                new ToolCallDeltaEvent("reply-1", "tool-call-1", "jy_user_get_by_id", "{\"id\":1}"),
                new ToolCallEndEvent("reply-1", "tool-call-1", "jy_user_get_by_id"),
                new ModelCallEndEvent("reply-1", new ChatUsage(100, 20, 0.6)),
                new RequireUserConfirmEvent("reply-1", List.of(toolCall)));
        Flux<AgentEvent> resumedRun = Flux.just(
                new ModelCallEndEvent("reply-1", new ChatUsage(30, 10, 0.3)),
                new ToolResultTextDeltaEvent(
                        "reply-1", "tool-call-1", "jy_user_get_by_id",
                        "{\"id\":1,\"name\":\"admin\"}"),
                new ToolResultEndEvent(
                        "reply-1", "tool-call-1", "jy_user_get_by_id", ToolResultState.SUCCESS),
                new TextBlockDeltaEvent("reply-1", "block-1", "查询完成。"),
                new AgentEndEvent("reply-1"));
        when(agent.streamEvents(any(List.class), any(RuntimeContext.class)))
                .thenReturn(firstRun, resumedRun);

        List<AgentChatStreamEventVO> pausedEvents =
                service.streamMessage(SESSION_ID, "查询 id=1 的用户").collectList().block();

        assertThat(pausedEvents).extracting(AgentChatStreamEventVO::getType)
                .contains("approval.required")
                .doesNotContain("run.completed");
        assertThat(pausedEvents.stream()
                .filter(event -> "approval.required".equals(event.getType()))
                .findFirst()
                .orElseThrow()
                .getApprovalTools()).hasSize(1);

        ArgumentCaptor<PendingApproval> pendingCaptor =
                ArgumentCaptor.forClass(PendingApproval.class);
        verify(approvalRegistry).register(
                pendingCaptor.capture(), any(Duration.class), any(Runnable.class));
        PendingApproval pending = pendingCaptor.getValue();
        when(approvalRegistry.take("000001", USER_ID, SESSION_ID)).thenReturn(pending);

        LoginVal login = new LoginVal();
        login.setUserId(String.valueOf(USER_ID));
        login.setTenantId("000001");
        UserContext.set(login);
        AgentApprovalDTO approval = new AgentApprovalDTO();
        approval.setDecision(AgentConstant.AGENT_APPROVAL_DECISION_APPROVE);
        approval.setComment("允许执行");
        List<AgentChatStreamEventVO> resumedEvents =
                service.resumeApproval(SESSION_ID, approval).collectList().block();

        assertThat(resumedEvents).extracting(AgentChatStreamEventVO::getType)
                .contains("tool.completed", "message.delta", "run.completed");
        assertThat(resumedEvents.stream()
                .filter(event -> "message.delta".equals(event.getType()))
                .map(AgentChatStreamEventVO::getDelta)
                .toList()).containsExactly("查询完成。");
        verify(toolParameterCipher).encrypt(
                anyString(), org.mockito.ArgumentMatchers.eq("000001"),
                org.mockito.ArgumentMatchers.eq("tool-call-1"));
        ArgumentCaptor<AgentRun> runCaptor = ArgumentCaptor.forClass(AgentRun.class);
        verify(runMapper).insert(runCaptor.capture());
        assertThat(runCaptor.getValue().getInputTokens()).isEqualTo(130);
        assertThat(runCaptor.getValue().getOutputTokens()).isEqualTo(30);
    }

    private AgentSession session() {
        AgentSession session = new AgentSession();
        session.setId(SESSION_ID);
        session.setUserId(USER_ID);
        session.setAgentId(AGENT_ID);
        session.setAgentVersionId(VERSION_ID);
        session.setTenantId("000001");
        session.setStatus(AgentConstant.AGENT_SESSION_STATUS_RUNNING);
        return session;
    }

    private AgentVersion version() {
        AgentVersion version = new AgentVersion();
        version.setId(VERSION_ID);
        version.setAgentId(AGENT_ID);
        version.setVersionNo(1);
        version.setModelConfigId(MODEL_CONFIG_ID);
        version.setModelName("deepseek-chat");
        version.setSystemPrompt("你是销售助手");
        version.setModelParams(new com.jycloud.api.agent.dto.AgentModelParamsDTO());
        version.getModelParams().setTemperature(new BigDecimal("0.7"));
        version.getModelParams().setTopP(new BigDecimal("0.9"));
        version.getModelParams().setMaxTokens(2048);
        AgentRuntimeConfigDTO runtimeConfig = new AgentRuntimeConfigDTO();
        runtimeConfig.setMaxIterations(1);
        runtimeConfig.setTimeoutSeconds(30);
        version.setRuntimeConfig(runtimeConfig);
        return version;
    }

    private AgentModelConfig modelConfig() {
        AgentModelConfig config = new AgentModelConfig();
        config.setId(MODEL_CONFIG_ID);
        config.setConfigCode("tenant-model");
        config.setProtocol(AgentConstant.MODEL_PROTOCOL_OPENAI_COMPATIBLE);
        config.setBaseUrl("http://model.example/v1");
        config.setCredentialCipher("cipher");
        config.setAllowedModels(List.of("deepseek-chat"));
        config.setStatus(AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED);
        config.setCredentialExpiresAt(LocalDateTime.now().plusDays(1));
        return config;
    }

    private AgentMessage userMessage() {
        AgentMessage message = new AgentMessage();
        message.setSequenceNo(1);
        message.setMessageRole(AgentConstant.AGENT_MESSAGE_ROLE_ASSISTANT);
        return message;
    }

    private AgentMessage previousUserMessage() {
        AgentMessage message = new AgentMessage();
        message.setSequenceNo(1);
        message.setMessageRole(AgentConstant.AGENT_MESSAGE_ROLE_USER);
        message.setContent("第一条消息");
        return message;
    }

    private AgentVersionTool toolBinding() {
        AgentVersionTool binding = new AgentVersionTool();
        binding.setToolId(7001L);
        binding.setToolCode("jy_user_get_by_id");
        binding.setToolName("根据用户ID查询用户");
        binding.setExecutionMode(AgentConstant.AGENT_TOOL_EXECUTION_AUTO);
        return binding;
    }
}
