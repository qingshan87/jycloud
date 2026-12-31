package com.jycloud.service.agent.service;

import com.jycloud.api.agent.dto.AgentApprovalDTO;
import com.jycloud.api.agent.vo.AgentChatStreamEventVO;
import reactor.core.publisher.Flux;

/**
 * Agent 会话运行服务。
 */
public interface AgentChatRuntimeService {

    /**
     * 执行一条用户消息并返回流式事件。
     *
     * @param sessionId 会话ID
     * @param content 用户消息
     * @return SSE业务事件流
     */
    Flux<AgentChatStreamEventVO> streamMessage(Long sessionId, String content);

    /**
     * 提交人工确认结果并恢复暂停中的运行。
     *
     * @param sessionId 会话ID
     * @param dto 确认请求
     * @return 恢复后的SSE业务事件流
     */
    Flux<AgentChatStreamEventVO> resumeApproval(Long sessionId, AgentApprovalDTO dto);
}
