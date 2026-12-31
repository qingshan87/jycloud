package com.jycloud.service.agent.service.impl;

import com.jycloud.api.agent.dto.AgentOperationsQueryDTO;
import com.jycloud.api.agent.vo.AgentOperationsAgentMetricVO;
import com.jycloud.api.agent.vo.AgentOperationsOverviewVO;
import com.jycloud.api.agent.vo.AgentOperationsSummaryVO;
import com.jycloud.service.agent.repository.mapper.AgentOperationsMapper;
import com.jycloud.service.agent.service.AgentOperationsService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 智能体运营概览业务实现。
 *
 * <p>调用链：AgentOperationsController → 本类 → AgentOperationsMapper。
 * 所有指标均从现有 Agent、运行和工具调用表实时聚合，不维护独立累计表。</p>
 */
@Service
@RequiredArgsConstructor
public class AgentOperationsServiceImpl implements AgentOperationsService {

    private final AgentOperationsMapper operationsMapper;

    /**
     * 组装运营概览并补齐成功率和查询时间范围。
     */
    @Override
    public AgentOperationsOverviewVO getOverview(AgentOperationsQueryDTO query) {
        AgentOperationsQueryDTO safeQuery = normalize(query);
        AgentOperationsSummaryVO agentCounts = operationsMapper.selectAgentCounts();
        AgentOperationsSummaryVO runSummary = operationsMapper.selectRunSummary(safeQuery);
        AgentOperationsSummaryVO summary = mergeSummary(agentCounts, runSummary);

        AgentOperationsOverviewVO overview = new AgentOperationsOverviewVO();
        overview.setSummary(summary);
        overview.setTrends(operationsMapper.selectTrends(safeQuery));
        overview.setAgents(operationsMapper.selectAgentRanking(safeQuery));
        overview.setModels(operationsMapper.selectModelRanking(safeQuery));
        overview.setTools(operationsMapper.selectToolRanking(safeQuery));
        fillAgentSuccessRates(overview);
        return overview;
    }

    /**
     * 把最近天数换算为自然日起止时间；48 小时内按小时聚合，否则按天聚合。
     */
    private static AgentOperationsQueryDTO normalize(AgentOperationsQueryDTO query) {
        AgentOperationsQueryDTO safeQuery =
                query == null ? new AgentOperationsQueryDTO() : query;
        int days = Math.min(Math.max(
                safeQuery.getDays() == null ? 7 : safeQuery.getDays(), 1), 365);
        LocalDateTime endTime = LocalDateTime.now();
        LocalDateTime startTime = endTime.toLocalDate()
                .minusDays(days - 1L)
                .atStartOfDay();
        safeQuery.setDays(days);
        safeQuery.setStartTime(startTime);
        safeQuery.setEndTime(endTime);
        safeQuery.setGranularity(days <= 2 ? "hour" : "day");
        return safeQuery;
    }

    /**
     * 合并 Agent 数量指标与时间范围内运行指标，并计算成功率。
     */
    private static AgentOperationsSummaryVO mergeSummary(
            AgentOperationsSummaryVO counts, AgentOperationsSummaryVO runs) {
        AgentOperationsSummaryVO summary =
                counts == null ? new AgentOperationsSummaryVO() : counts;
        AgentOperationsSummaryVO usage =
                runs == null ? new AgentOperationsSummaryVO() : runs;
        summary.setActiveUsers(usage.getActiveUsers());
        summary.setSessionCount(usage.getSessionCount());
        summary.setRunCount(usage.getRunCount());
        summary.setSuccessCount(usage.getSuccessCount());
        summary.setFailedCount(usage.getFailedCount());
        summary.setInputTokens(usage.getInputTokens());
        summary.setOutputTokens(usage.getOutputTokens());
        summary.setTotalTokens(usage.getTotalTokens());
        summary.setAverageDurationMs(usage.getAverageDurationMs());
        summary.setSuccessRate(percent(usage.getSuccessCount(), usage.getRunCount()));
        return summary;
    }

    /**
     * 为 Agent 排行补充成功率。
     */
    private static void fillAgentSuccessRates(AgentOperationsOverviewVO overview) {
        if (overview.getAgents() == null) {
            return;
        }
        for (AgentOperationsAgentMetricVO agent : overview.getAgents()) {
            agent.setSuccessRate(percent(agent.getSuccessCount(), agent.getRunCount()));
        }
    }

    private static BigDecimal percent(Long part, Long total) {
        long denominator = total == null ? 0 : total;
        if (denominator <= 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        long numerator = part == null ? 0 : part;
        return BigDecimal.valueOf(numerator)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(denominator), 1, RoundingMode.HALF_UP);
    }
}
