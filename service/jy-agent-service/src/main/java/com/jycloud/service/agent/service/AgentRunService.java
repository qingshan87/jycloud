package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.agent.dto.AgentRunAuditQueryDTO;
import com.jycloud.api.agent.entity.AgentRun;
import com.jycloud.api.agent.vo.AgentRunAuditDetailVO;
import com.jycloud.api.agent.vo.AgentRunAuditOverviewVO;
import com.jycloud.api.agent.vo.AgentRunAuditPageVO;
import com.jycloud.api.agent.vo.AgentRunAuditSummaryVO;

/**
 * Agent 运行审计和监控服务契约。
 *
 * <p>列表和详情用于定位单次运行；汇总、维度排行和趋势用于治理监控。
 * 所有查询限定当前租户，不返回完整会话正文。</p>
 */
public interface AgentRunService extends IService<AgentRun> {

    /**
     * 查询当前租户的运行审计列表。
     *
     * @param query 查询条件
     * @return 运行审计分页
     */
    IPage<AgentRunAuditPageVO> pageAudit(AgentRunAuditQueryDTO query);

    /**
     * 查询当前租户的运行审计详情。
     *
     * @param runId 运行ID
     * @return 运行、Token 和工具调用摘要
     */
    AgentRunAuditDetailVO getAuditDetail(Long runId);

    /**
     * 汇总当前筛选范围内的运行状态和 Token 用量。
     *
     * @param query 查询条件
     * @return 汇总结果
     */
    AgentRunAuditSummaryVO summarizeAudit(AgentRunAuditQueryDTO query);

    /**
     * 查询运行健康、异常、维度和趋势监控数据。
     *
     * @param query 查询条件
     * @return 监控概览
     */
    AgentRunAuditOverviewVO getAuditOverview(AgentRunAuditQueryDTO query);
}
