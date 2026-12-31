package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jycloud.api.agent.entity.AgentMessage;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.vo.AgentMessageVO;
import com.jycloud.service.agent.repository.mapper.AgentMessageMapper;
import com.jycloud.service.agent.service.AgentMessageService;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.service.agent.service.AgentSessionService;
import com.jycloud.tool.common.base.QueryRequest;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Agent 最终消息查询业务实现。
 *
 * <p>调用链：AgentSessionController → 本类 → 会话服务和消息 Mapper。
 * 历史消息只返回当前用户本人的会话，Redis AgentState 不替代数据库历史。</p>
 */
@Service
@RequiredArgsConstructor
public class AgentMessageServiceImpl extends ServiceImpl<AgentMessageMapper, AgentMessage> implements AgentMessageService {

    private final AgentSessionService sessionService;

    /**
     * 分页查询当前用户会话的最终消息，按 sequenceNo 倒序返回供前端翻转展示。
     */
    @Override
    public IPage<AgentMessageVO> pageOwnedSessionMessages(Long sessionId, QueryRequest query) {
        Long userId = currentUserId();
        AgentSession session = sessionId == null ? null : sessionService.getById(sessionId);
        if (session == null || !userId.equals(session.getUserId())) {
            throw new SysException("会话不存在或无权访问");
        }
        int pageNum = query == null ? 1 : query.getPageNum();
        int pageSize = query == null ? 50 : query.getPageSize();
        pageSize = Math.min(Math.max(pageSize, 1), 100);

        IPage<AgentMessage> page = this.page(
                new Page<>(Math.max(pageNum, 1), pageSize),
                new LambdaQueryWrapper<AgentMessage>()
                        .eq(AgentMessage::getSessionId, sessionId)
                        .eq(AgentMessage::getUserId, userId)
                        .orderByDesc(AgentMessage::getSequenceNo));
        return page.convert(this::toVO);
    }

    private AgentMessageVO toVO(AgentMessage message) {
        AgentMessageVO vo = new AgentMessageVO();
        vo.setId(message.getId());
        vo.setRunId(message.getRunId());
        vo.setAgentReplyId(message.getAgentReplyId());
        vo.setSequenceNo(message.getSequenceNo());
        vo.setMessageRole(message.getMessageRole());
        vo.setContentFormat(message.getContentFormat());
        vo.setContent(message.getContent());
        vo.setCreateTime(message.getCreateTime());
        return vo;
    }

    private static Long currentUserId() {
        try {
            return Long.valueOf(UserContext.getUserId());
        } catch (Exception e) {
            throw new SysException("无法获取当前用户");
        }
    }
}
