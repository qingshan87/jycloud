package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.entity.AgentToolCall;
import com.jycloud.api.agent.vo.AgentToolCallVO;
import com.jycloud.api.agent.vo.AgentToolAuditMetricVO;
import com.jycloud.service.agent.repository.mapper.AgentToolCallMapper;
import com.jycloud.service.agent.service.AgentSessionService;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * Agent 工具调用轨迹查询测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentToolCallServiceImplTest {

    private static final Long USER_ID = 9L;
    private static final Long SESSION_ID = 4001L;

    @Mock
    private AgentSessionService sessionService;
    @Mock
    private AgentToolCallMapper toolCallMapper;

    private AgentToolCallServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentToolCall.class);
        service = new AgentToolCallServiceImpl(sessionService);
        ReflectionTestUtils.setField(service, "baseMapper", toolCallMapper);

        LoginVal login = new LoginVal();
        login.setUserId(String.valueOf(USER_ID));
        login.setTenantId("000001");
        UserContext.set(login);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldReturnOwnedSessionToolCalls() {
        when(sessionService.getById(SESSION_ID)).thenReturn(session(USER_ID));
        when(toolCallMapper.selectList(any())).thenReturn(List.of(toolCall()));

        List<AgentToolCallVO> result = service.listOwnedSessionToolCalls(SESSION_ID);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).getAgentToolCallId()).isEqualTo("tool-call-1");
        assertThat(result.get(0).getStatus()).isEqualTo(3);
        assertThat(result.get(0).getDurationMs()).isEqualTo(120);
    }

    @Test
    void shouldRejectAnotherUsersSession() {
        when(sessionService.getById(SESSION_ID)).thenReturn(session(99L));

        assertThatThrownBy(() -> service.listOwnedSessionToolCalls(SESSION_ID))
                .isInstanceOf(SysException.class)
                .hasMessage("会话不存在或无权访问");
    }

    @Test
    void shouldListToolCallsByRunForAudit() {
        when(toolCallMapper.selectList(any())).thenReturn(List.of(toolCall()));

        List<AgentToolCallVO> result = service.listByRunIdForAudit(5001L);

        assertThat(result).singleElement()
                .satisfies(tool -> assertThat(tool.getToolCode())
                        .isEqualTo("jy_user_get_by_id"));
    }

    @Test
    void shouldListToolCallMetricsForAuditOverview() {
        AgentToolAuditMetricVO metric = new AgentToolAuditMetricVO();
        metric.setToolCode("jy_user_get_by_id");
        metric.setCallCount(3L);
        when(toolCallMapper.selectAuditToolMetrics(any())).thenReturn(List.of(metric));

        List<AgentToolAuditMetricVO> result =
                service.listAuditMetrics(new com.jycloud.api.agent.dto.AgentRunAuditQueryDTO());

        assertThat(result).singleElement()
                .extracting(AgentToolAuditMetricVO::getCallCount)
                .isEqualTo(3L);
    }

    private AgentSession session(Long userId) {
        AgentSession session = new AgentSession();
        session.setId(SESSION_ID);
        session.setUserId(userId);
        return session;
    }

    private AgentToolCall toolCall() {
        AgentToolCall toolCall = new AgentToolCall();
        toolCall.setId(6001L);
        toolCall.setRunId(5001L);
        toolCall.setAgentToolCallId("tool-call-1");
        toolCall.setToolSource(1);
        toolCall.setToolCode("jy_user_get_by_id");
        toolCall.setToolName("根据用户ID查询用户");
        toolCall.setPermissionDecision(1);
        toolCall.setStatus(3);
        toolCall.setStartedAt(LocalDateTime.now().minusSeconds(1));
        toolCall.setFinishedAt(LocalDateTime.now());
        toolCall.setDurationMs(120);
        return toolCall;
    }
}
