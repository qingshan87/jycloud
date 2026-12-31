package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jycloud.api.agent.dto.AgentRunAuditQueryDTO;
import com.jycloud.api.agent.vo.AgentRunAuditDetailVO;
import com.jycloud.api.agent.vo.AgentRunAgentMetricVO;
import com.jycloud.api.agent.vo.AgentRunAuditOverviewVO;
import com.jycloud.api.agent.vo.AgentRunAuditPageVO;
import com.jycloud.api.agent.vo.AgentRunAuditSummaryVO;
import com.jycloud.api.agent.vo.AgentRunErrorMetricVO;
import com.jycloud.api.agent.vo.AgentRunModelMetricVO;
import com.jycloud.api.agent.vo.AgentRunTrendMetricVO;
import com.jycloud.api.agent.vo.AgentToolAuditMetricVO;
import com.jycloud.api.agent.vo.AgentToolCallVO;
import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.service.agent.repository.mapper.AgentRunMapper;
import com.jycloud.service.agent.service.AgentToolCallService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Agent 运行审计查询、Token 汇总和用户名称回填测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentRunServiceImplTest {

    private static final Long RUN_ID = 5001L;
    private static final Long USER_ID = 9L;

    @Mock
    private AgentRunMapper runMapper;
    @Mock
    private AgentToolCallService toolCallService;
    @Mock
    private IUserClient userClient;

    private AgentRunServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AgentRunServiceImpl(toolCallService, userClient);
        ReflectionTestUtils.setField(service, "baseMapper", runMapper);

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
    void shouldPageAuditAndFillUserName() {
        Page<AgentRunAuditPageVO> page = new Page<>(1, 10);
        page.setRecords(List.of(run()));
        page.setTotal(1);
        when(runMapper.selectAuditPage(any(), any())).thenReturn(page);
        when(userClient.getUsersByTenantAndIds("000001", List.of("9")))
                .thenReturn(ServerResponse.successData(List.of(user())));
        AgentRunAuditQueryDTO query = new AgentRunAuditQueryDTO();
        query.setPageNum(1);
        query.setPageSize(10);
        query.setKeyword(" 销售 ");

        var result = service.pageAudit(query);

        assertThat(result.getTotal()).isEqualTo(1);
        assertThat(result.getRecords()).singleElement()
                .satisfies(row -> {
                    assertThat(row.getUserName()).isEqualTo("张三");
                    assertThat(row.getInputTokens()).isEqualTo(120);
                    assertThat(row.getOutputTokens()).isEqualTo(30);
                    assertThat(row.getTotalTokens()).isEqualTo(150);
                });
        verify(runMapper).selectAuditPage(any(), any());
    }

    @Test
    void shouldReturnAuditSummaryWithTokens() {
        AgentRunAuditSummaryVO summary = new AgentRunAuditSummaryVO();
        summary.setRunCount(3L);
        summary.setInputTokens(600L);
        summary.setOutputTokens(150L);
        summary.setTotalTokens(750L);
        when(runMapper.selectAuditSummary(any())).thenReturn(summary);

        AgentRunAuditSummaryVO result =
                service.summarizeAudit(new AgentRunAuditQueryDTO());

        assertThat(result.getRunCount()).isEqualTo(3);
        assertThat(result.getTotalTokens()).isEqualTo(750);
    }

    @Test
    void shouldReturnAuditMonitoringOverview() {
        AgentRunAuditSummaryVO summary = new AgentRunAuditSummaryVO();
        summary.setRunCount(10L);
        summary.setSuccessCount(8L);
        summary.setFailedCount(2L);
        summary.setTotalTokens(1000L);
        AgentRunErrorMetricVO error = new AgentRunErrorMetricVO();
        error.setErrorCode("MODEL_TIMEOUT");
        error.setRunCount(2L);
        AgentRunAgentMetricVO agent = new AgentRunAgentMetricVO();
        agent.setAgentName("销售助手");
        AgentRunModelMetricVO model = new AgentRunModelMetricVO();
        model.setModelName("deepseek-chat");
        AgentToolAuditMetricVO tool = new AgentToolAuditMetricVO();
        tool.setToolName("根据用户ID查询用户");
        AgentRunTrendMetricVO trend = new AgentRunTrendMetricVO();
        trend.setTimeBucket("2026-11-16");
        when(runMapper.selectAuditSummary(any())).thenReturn(summary);
        when(runMapper.selectAuditErrorMetrics(any())).thenReturn(List.of(error));
        when(runMapper.selectAuditAgentMetrics(any())).thenReturn(List.of(agent));
        when(runMapper.selectAuditModelMetrics(any())).thenReturn(List.of(model));
        when(toolCallService.listAuditMetrics(any())).thenReturn(List.of(tool));
        when(runMapper.selectAuditTrendMetrics(any())).thenReturn(List.of(trend));

        AgentRunAuditOverviewVO result =
                service.getAuditOverview(new AgentRunAuditQueryDTO());

        assertThat(result.getSummary().getRunCount()).isEqualTo(10);
        assertThat(result.getErrors()).singleElement()
                .extracting(AgentRunErrorMetricVO::getErrorCode)
                .isEqualTo("MODEL_TIMEOUT");
        assertThat(result.getAgents()).hasSize(1);
        assertThat(result.getModels()).hasSize(1);
        assertThat(result.getTools()).hasSize(1);
        assertThat(result.getTrends()).hasSize(1);
    }

    @Test
    void shouldReturnRunDetailWithToolCallSummaries() {
        AgentRunAuditDetailVO detail = new AgentRunAuditDetailVO();
        detail.setId(RUN_ID);
        detail.setUserId(USER_ID);
        detail.setAgentName("销售助手");
        AgentToolCallVO toolCall = new AgentToolCallVO();
        toolCall.setToolName("根据用户ID查询用户");
        when(runMapper.selectAuditDetail(RUN_ID)).thenReturn(detail);
        when(userClient.getUsersByTenantAndIds("000001", List.of("9")))
                .thenReturn(ServerResponse.successData(List.of(user())));
        when(toolCallService.listByRunIdForAudit(RUN_ID)).thenReturn(List.of(toolCall));

        AgentRunAuditDetailVO result = service.getAuditDetail(RUN_ID);

        assertThat(result.getUserName()).isEqualTo("张三");
        assertThat(result.getToolCalls()).extracting(AgentToolCallVO::getToolName)
                .containsExactly("根据用户ID查询用户");
    }

    @Test
    void shouldRejectInvalidTimeRange() {
        AgentRunAuditQueryDTO query = new AgentRunAuditQueryDTO();
        query.setStartTime(LocalDateTime.now());
        query.setEndTime(LocalDateTime.now().minusMinutes(1));

        assertThatThrownBy(() -> service.pageAudit(query))
                .isInstanceOf(SysException.class)
                .hasMessage("开始时间不能晚于结束时间");
    }

    private AgentRunAuditPageVO run() {
        AgentRunAuditPageVO run = new AgentRunAuditPageVO();
        run.setId(RUN_ID);
        run.setUserId(USER_ID);
        run.setAgentName("销售助手");
        run.setModelName("deepseek-chat");
        run.setInputTokens(120);
        run.setOutputTokens(30);
        run.setTotalTokens(150L);
        run.setStartedAt(LocalDateTime.now());
        return run;
    }

    private UserVO user() {
        UserVO user = new UserVO();
        user.setUserId(USER_ID);
        user.setRealname("张三");
        user.setUsername("zhangsan");
        return user;
    }
}
