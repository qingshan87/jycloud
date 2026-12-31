package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.dto.AgentRunAuditQueryDTO;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.entity.AgentToolCall;
import com.jycloud.api.agent.vo.AgentToolAuditMetricVO;
import com.jycloud.api.agent.vo.AgentToolCallVO;
import com.jycloud.service.agent.repository.mapper.AgentToolCallMapper;
import com.jycloud.service.agent.service.AgentSessionService;
import com.jycloud.service.agent.service.AgentToolCallService;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Agent 工具调用轨迹查询业务实现。
 *
 * <p>用户会话轨迹按当前用户校验；运行审计轨迹供具备 audit:view 的管理接口使用。
 * VO 不返回加密参数、参数 Hash、审批人等内部字段。</p>
 */
@Service
@RequiredArgsConstructor
public class AgentToolCallServiceImpl
        extends ServiceImpl<AgentToolCallMapper, AgentToolCall>
        implements AgentToolCallService {

    private final AgentSessionService sessionService;

    /**
     * 查询当前用户本人会话的工具轨迹。
     */
    @Override
    public List<AgentToolCallVO> listOwnedSessionToolCalls(Long sessionId) {
        Long userId = currentUserId();
        AgentSession session = sessionId == null ? null : sessionService.getById(sessionId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new SysException("会话不存在或无权访问");
        }
        return this.list(new LambdaQueryWrapper<AgentToolCall>()
                        .eq(AgentToolCall::getSessionId, sessionId)
                        .eq(AgentToolCall::getUserId, userId)
                        .orderByAsc(AgentToolCall::getStartedAt)
                        .orderByAsc(AgentToolCall::getId)
                        .last("LIMIT 200"))
                .stream()
                .map(AgentToolCallVO::from)
                .toList();
    }

    /**
     * 查询指定 Run 的工具轨迹，用于运行审计详情。
     */
    @Override
    public List<AgentToolCallVO> listByRunIdForAudit(Long runId) {
        if (runId == null) {
            return List.of();
        }
        return this.list(new LambdaQueryWrapper<AgentToolCall>()
                        .eq(AgentToolCall::getRunId, runId)
                        .orderByAsc(AgentToolCall::getStartedAt)
                        .orderByAsc(AgentToolCall::getId)
                        .last("LIMIT 500"))
                .stream()
                .map(AgentToolCallVO::from)
                .toList();
    }

    /**
     * 查询工具维度聚合指标，用于运行监控。
     */
    @Override
    public List<AgentToolAuditMetricVO> listAuditMetrics(AgentRunAuditQueryDTO query) {
        return this.baseMapper.selectAuditToolMetrics(
                query == null ? new AgentRunAuditQueryDTO() : query);
    }

    private static Long currentUserId() {
        try {
            return Long.valueOf(UserContext.getUserId());
        } catch (Exception e) {
            throw new SysException("无法获取当前用户");
        }
    }
}
