package com.jycloud.service.agent.service.impl;

import com.jycloud.api.agent.dto.AgentOperationsQueryDTO;
import com.jycloud.api.agent.vo.AgentOperationsAgentMetricVO;
import com.jycloud.api.agent.vo.AgentOperationsOverviewVO;
import com.jycloud.api.agent.vo.AgentOperationsSummaryVO;
import com.jycloud.service.agent.repository.mapper.AgentOperationsMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 智能体运营概览聚合测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentOperationsServiceImplTest {

    @Mock
    private AgentOperationsMapper operationsMapper;

    @Test
    void shouldMergeAgentAndRunMetrics() {
        AgentOperationsSummaryVO counts = new AgentOperationsSummaryVO();
        counts.setTotalAgents(18L);
        counts.setPublishedAgents(12L);
        AgentOperationsSummaryVO usage = new AgentOperationsSummaryVO();
        usage.setActiveUsers(86L);
        usage.setSessionCount(1248L);
        usage.setRunCount(4862L);
        usage.setSuccessCount(4706L);
        usage.setFailedCount(156L);
        usage.setTotalTokens(2864000L);
        AgentOperationsAgentMetricVO agent = new AgentOperationsAgentMetricVO();
        agent.setRunCount(100L);
        agent.setSuccessCount(98L);
        when(operationsMapper.selectAgentCounts()).thenReturn(counts);
        when(operationsMapper.selectRunSummary(any())).thenReturn(usage);
        when(operationsMapper.selectAgentRanking(any())).thenReturn(List.of(agent));
        when(operationsMapper.selectTrends(any())).thenReturn(List.of());
        when(operationsMapper.selectModelRanking(any())).thenReturn(List.of());
        when(operationsMapper.selectToolRanking(any())).thenReturn(List.of());

        AgentOperationsServiceImpl service =
                new AgentOperationsServiceImpl(operationsMapper);
        AgentOperationsOverviewVO result =
                service.getOverview(new AgentOperationsQueryDTO());

        assertThat(result.getSummary().getTotalAgents()).isEqualTo(18);
        assertThat(result.getSummary().getActiveUsers()).isEqualTo(86);
        assertThat(result.getSummary().getSuccessRate()).isEqualByComparingTo("96.8");
        assertThat(result.getAgents()).singleElement()
                .satisfies(item -> assertThat(item.getSuccessRate())
                        .isEqualByComparingTo("98.0"));
    }
}
