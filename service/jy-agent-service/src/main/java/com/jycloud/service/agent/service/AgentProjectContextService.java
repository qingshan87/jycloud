package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.agent.dto.AgentProjectContextFormDTO;
import com.jycloud.api.agent.dto.AgentProjectContextQueryDTO;
import com.jycloud.api.agent.entity.AgentProjectContext;
import com.jycloud.api.agent.vo.AgentProjectContextVO;

import java.util.List;

/**
 * 用户项目上下文服务契约。
 *
 * <p>上下文按 tenantId + userId + projectId 隔离；普通 CRUD 与 Agent 提议确认
 * 分开，只有有效且未过期记录进入 Runtime 快照。</p>
 */
public interface AgentProjectContextService extends IService<AgentProjectContext> {

    /**
     * 分页查询项目上下文。
     */
    IPage<AgentProjectContextVO> pageOwnedProjectContexts(
            Long projectId, AgentProjectContextQueryDTO query);

    /**
     * 用户手工新增有效上下文。
     */
    Long createContext(Long projectId, AgentProjectContextFormDTO dto);

    /**
     * 修改非待确认上下文。
     */
    void updateContext(Long projectId, Long contextId, AgentProjectContextFormDTO dto);

    /**
     * 启用或停用上下文。
     */
    void changeContextStatus(Long projectId, Long contextId, Integer status);

    /**
     * 删除上下文。
     */
    void deleteContext(Long projectId, Long contextId);

    /**
     * 创建 Agent 提议的待确认上下文。
     *
     * @return 待确认上下文ID
     */
    Long createProposal(
            Long projectId,
            Long userId,
            Long agentId,
            Long sessionId,
            Long messageId,
            AgentProjectContextFormDTO dto);

    /**
     * 用户确认或拒绝待确认提议。
     */
    void confirmProposal(Long projectId, Long contextId, boolean approved);

    /**
     * 构建一次 Run 使用的上下文提示和实际上下文ID。
     */
    ProjectContextSnapshot buildSnapshot(Long projectId, Long userId, String query);

    /**
     * 本轮运行使用的项目上下文快照。
     *
     * @param prompt 注入模型的项目上下文文本
     * @param contextIds 使用的上下文ID
     */
    record ProjectContextSnapshot(String prompt, List<Long> contextIds) {

        public boolean isEmpty() {
            return contextIds == null || contextIds.isEmpty();
        }
    }
}
