package com.jycloud.service.agent.service;

import com.jycloud.api.agent.entity.AgentMessage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.agent.vo.AgentMessageVO;
import com.jycloud.tool.common.base.QueryRequest;

/**
 * <p>
 * Agent会话最终消息 服务类
 * </p>
 *
 * @author jycloud
 * @since 2026-11-10
 */
public interface AgentMessageService extends IService<AgentMessage> {

    /**
     * 分页查询当前用户本人的会话消息，按会话内顺序倒序返回。
     *
     * @param sessionId 会话ID
     * @param query 分页参数
     * @return 消息分页
     */
    IPage<AgentMessageVO> pageOwnedSessionMessages(Long sessionId, QueryRequest query);
}
