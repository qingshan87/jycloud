package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.agent.dto.AgentSessionCreateDTO;
import com.jycloud.api.agent.dto.AgentSessionQueryDTO;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.vo.AgentSessionPageVO;
import com.jycloud.api.agent.vo.AgentSessionVO;

/**
 * Agent 会话生命周期服务契约。
 *
 * <p>创建会话时固化 Agent 版本和可选项目归属；查询与管理操作只允许当前用户
 * 操作本人会话。聊天 Runtime 在每次运行前重新校验授权和模型状态。</p>
 */
public interface AgentSessionService extends IService<AgentSession> {

    /**
     * 创建当前用户的普通会话，并固化 Agent 当前发布版本。
     *
     * @param dto 创建请求
     * @return 新会话信息
     */
    AgentSessionVO createOrdinarySession(AgentSessionCreateDTO dto);

    /**
     * 查询当前用户本人的会话详情。
     *
     * @param sessionId 会话ID
     * @return 会话信息
     */
    AgentSessionVO getOwnedSession(Long sessionId);

    /**
     * 重命名当前用户本人的会话。
     *
     * @param sessionId 会话ID
     * @param title 新标题
     */
    void renameOwnedSession(Long sessionId, String title);

    /**
     * 分页查询当前用户本人的会话。
     *
     * @param query 查询条件
     * @return 会话分页
     */
    IPage<AgentSessionPageVO> pageOwnedSessions(AgentSessionQueryDTO query);

    /**
     * 结束当前用户本人的会话。
     *
     * @param sessionId 会话ID
     */
    void closeOwnedSession(Long sessionId);

    /**
     * 归档当前用户本人的会话。
     *
     * @param sessionId 会话ID
     */
    void archiveOwnedSession(Long sessionId);

    /**
     * 删除当前用户本人的会话。
     *
     * @param sessionId 会话ID
     */
    void deleteOwnedSession(Long sessionId);
}
