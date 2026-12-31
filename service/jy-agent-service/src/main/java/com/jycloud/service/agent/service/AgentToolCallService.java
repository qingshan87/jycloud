package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.agent.dto.AgentRunAuditQueryDTO;
import com.jycloud.api.agent.entity.AgentToolCall;
import com.jycloud.api.agent.vo.AgentToolAuditMetricVO;
import com.jycloud.api.agent.vo.AgentToolCallVO;

import java.util.List;

/**
 * Agent 工具调用轨迹服务。
 */
public interface AgentToolCallService extends IService<AgentToolCall> {

    /**
     * 查询当前用户本人的会话工具调用轨迹。
     *
     * @param sessionId 会话ID
     * @return 按开始时间正序排列的工具调用轨迹
     */
    List<AgentToolCallVO> listOwnedSessionToolCalls(Long sessionId);

    /**
     * 查询指定运行的工具调用审计轨迹。
     *
     * @param runId 运行ID
     * @return 工具调用轨迹
     */
    List<AgentToolCallVO> listByRunIdForAudit(Long runId);

    /**
     * 查询运行监控时间范围内的工具调用聚合。
     *
     * @param query 运行审计查询条件
     * @return 工具调用统计
     */
    List<AgentToolAuditMetricVO> listAuditMetrics(AgentRunAuditQueryDTO query);
}
