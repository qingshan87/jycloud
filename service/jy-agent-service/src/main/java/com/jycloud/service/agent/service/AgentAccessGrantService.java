package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.agent.dto.AgentAccessGrantSaveDTO;
import com.jycloud.api.agent.dto.AgentAvailableQueryDTO;
import com.jycloud.api.agent.entity.AgentAccessGrant;
import com.jycloud.api.agent.vo.AgentAvailableVO;
import com.jycloud.api.agent.vo.AgentGrantOverviewVO;

/**
 * <p>
 * Agent指定授权 服务类
 * </p>
 *
 * @author jycloud
 * @since 2026-11-09
 */
public interface AgentAccessGrantService extends IService<AgentAccessGrant> {

    /**
     * 查询 Agent 当前可见范围与授权清单。
     *
     * @param agentId Agent定义ID
     * @return 授权清单
     */
    AgentGrantOverviewVO getOverview(Long agentId);

    /**
     * 批量新增授权对象。
     *
     * @param dto 授权请求
     */
    void addGrants(AgentAccessGrantSaveDTO dto);

    /**
     * 批量撤销授权对象。
     *
     * @param dto 撤销请求
     */
    void removeGrants(AgentAccessGrantSaveDTO dto);

    /**
     * 分页查询当前用户可用 Agent。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    IPage<AgentAvailableVO> pageAvailable(AgentAvailableQueryDTO query);

    /**
     * 查询当前用户可用的单个 Agent，并返回不可用原因。
     *
     * @param agentId Agent定义ID
     * @return 可用Agent信息
     */
    AgentAvailableVO getAvailableDetail(Long agentId);

    /**
     * 校验当前用户当前租户可以使用指定 Agent。
     *
     * <p>只校验发布状态和用户授权，不校验当前发布版本的模型状态；
     * 已有会话应继续校验其固定的 Agent 版本。</p>
     *
     * @param agentId Agent定义ID
     */
    void assertCanUseAgent(Long agentId);
}
