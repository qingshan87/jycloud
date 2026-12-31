package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.dto.AgentRunAuditQueryDTO;
import com.jycloud.api.agent.entity.AgentRun;
import com.jycloud.api.agent.vo.AgentRunAuditDetailVO;
import com.jycloud.api.agent.vo.AgentRunAuditOverviewVO;
import com.jycloud.api.agent.vo.AgentRunAuditPageVO;
import com.jycloud.api.agent.vo.AgentRunAuditSummaryVO;
import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.service.agent.repository.mapper.AgentRunMapper;
import com.jycloud.service.agent.service.AgentToolCallService;
import com.jycloud.service.agent.service.AgentRunService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Agent 运行审计与监控业务实现。
 *
 * <p>调用链：AgentRunAuditController → 本类 → AgentRunMapper、AgentToolCallService
 * 和用户服务。租户隔离由插件完成；用户名称属于辅助展示，回填失败不影响审计结果。</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgentRunServiceImpl extends ServiceImpl<AgentRunMapper, AgentRun> implements AgentRunService {

    private final AgentToolCallService toolCallService;
    private final IUserClient userClient;

    /**
     * 分页查询运行明细，并回填用户名称。
     */
    @Override
    public IPage<AgentRunAuditPageVO> pageAudit(AgentRunAuditQueryDTO query) {
        AgentRunAuditQueryDTO safeQuery = normalizeQuery(query);
        Page<AgentRunAuditPageVO> page = new Page<>(
                Math.max(safeQuery.getPageNum(), 1),
                Math.min(Math.max(safeQuery.getPageSize(), 1), 100));
        IPage<AgentRunAuditPageVO> result =
                this.baseMapper.selectAuditPage(page, safeQuery);
        fillUserNames(result.getRecords());
        return result;
    }

    /**
     * 查询单次运行详情、Token 和关联工具调用轨迹。
     */
    @Override
    public AgentRunAuditDetailVO getAuditDetail(Long runId) {
        AgentRunAuditDetailVO detail =
                runId == null ? null : this.baseMapper.selectAuditDetail(runId);
        if (detail == null) {
            throw new SysException("运行记录不存在");
        }
        fillUserNames(List.of(detail));
        detail.setToolCalls(toolCallService.listByRunIdForAudit(runId));
        return detail;
    }

    /**
     * 汇总当前筛选范围的运行数、状态和 Token。
     */
    @Override
    public AgentRunAuditSummaryVO summarizeAudit(AgentRunAuditQueryDTO query) {
        return this.baseMapper.selectAuditSummary(normalizeQuery(query));
    }

    /**
     * 组装运行监控概览：汇总、异常、Agent/模型/工具排行和趋势。
     *
     * <p>没有时间条件时默认最近 7 天；48 小时内按小时分组，否则按天分组。</p>
     */
    @Override
    public AgentRunAuditOverviewVO getAuditOverview(AgentRunAuditQueryDTO query) {
        AgentRunAuditQueryDTO safeQuery = normalizeOverviewQuery(query);
        AgentRunAuditOverviewVO overview = new AgentRunAuditOverviewVO();
        overview.setSummary(this.baseMapper.selectAuditSummary(safeQuery));
        overview.setErrors(this.baseMapper.selectAuditErrorMetrics(safeQuery));
        overview.setAgents(this.baseMapper.selectAuditAgentMetrics(safeQuery));
        overview.setModels(this.baseMapper.selectAuditModelMetrics(safeQuery));
        overview.setTools(toolCallService.listAuditMetrics(safeQuery));
        overview.setTrends(this.baseMapper.selectAuditTrendMetrics(safeQuery));
        return overview;
    }

    /**
     * 校验时间范围并裁剪查询关键词。
     */
    private static AgentRunAuditQueryDTO normalizeQuery(AgentRunAuditQueryDTO query) {
        AgentRunAuditQueryDTO safeQuery =
                query == null ? new AgentRunAuditQueryDTO() : query;
        safeQuery.setKeyword(StringUtils.trimToNull(safeQuery.getKeyword()));
        if (safeQuery.getStartTime() != null
                && safeQuery.getEndTime() != null
                && safeQuery.getStartTime().isAfter(safeQuery.getEndTime())) {
            throw new SysException("开始时间不能晚于结束时间");
        }
        return safeQuery;
    }

    /**
     * 为监控查询补齐时间范围并决定趋势粒度。
     */
    private static AgentRunAuditQueryDTO normalizeOverviewQuery(AgentRunAuditQueryDTO query) {
        AgentRunAuditQueryDTO safeQuery = normalizeQuery(query);
        LocalDateTime now = LocalDateTime.now();
        if (safeQuery.getEndTime() == null) {
            safeQuery.setEndTime(now);
        }
        if (safeQuery.getStartTime() == null) {
            safeQuery.setStartTime(safeQuery.getEndTime().minusDays(7));
        }
        long hours = Duration.between(
                safeQuery.getStartTime(), safeQuery.getEndTime()).toHours();
        safeQuery.setGranularity(hours <= 48 ? "hour" : "day");
        return safeQuery;
    }

    private void fillUserNames(List<? extends AgentRunAuditPageVO> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<String> userIds = rows.stream()
                .map(AgentRunAuditPageVO::getUserId)
                .filter(id -> id != null)
                .map(String::valueOf)
                .distinct()
                .toList();
        if (userIds.isEmpty()) {
            return;
        }
        try {
            ServerResponse<List<UserVO>> response =
                    userClient.getUsersByTenantAndIds(UserContext.getTenantId(), userIds);
            if (!ServerResponse.isSuccess(response) || response.getData() == null) {
                return;
            }
            Map<Long, String> names = new HashMap<>();
            response.getData().forEach(user ->
                    names.put(user.getUserId(), displayName(user)));
            rows.forEach(row -> row.setUserName(names.get(row.getUserId())));
        } catch (Exception e) {
            log.warn("回填运行审计用户名称失败, errorType={}", e.getClass().getSimpleName());
        }
    }

    private static String displayName(UserVO user) {
        return StringUtils.defaultIfBlank(
                user.getRealname(),
                StringUtils.defaultIfBlank(user.getUsername(), "用户"));
    }
}
