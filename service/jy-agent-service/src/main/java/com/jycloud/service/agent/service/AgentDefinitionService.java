package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.agent.dto.AgentDefinitionQueryDTO;
import com.jycloud.api.agent.dto.AgentDefinitionSaveDTO;
import com.jycloud.api.agent.entity.AgentDefinition;
import com.jycloud.api.agent.vo.AgentDefinitionVO;

/**
 * 租户 Agent 定义服务。
 */
public interface AgentDefinitionService extends IService<AgentDefinition> {

    /**
     * 分页查询 Agent 定义。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    IPage<AgentDefinitionVO> pageByCondition(AgentDefinitionQueryDTO query);

    /**
     * 查询 Agent 定义详情和版本概要。
     *
     * @param id Agent定义ID
     * @return Agent定义
     */
    AgentDefinitionVO getDetail(Long id);

    /**
     * 创建 Agent 定义草稿。
     *
     * @param dto 保存请求
     * @return Agent定义ID
     */
    Long createDefinition(AgentDefinitionSaveDTO dto);

    /**
     * 修改未发布 Agent 的基础信息。
     *
     * @param id Agent定义ID
     * @param dto 保存请求
     */
    void updateDefinition(Long id, AgentDefinitionSaveDTO dto);

    /**
     * 启用或停用 Agent。
     *
     * @param id Agent定义ID
     * @param targetStatus 目标状态 1=启用 2=停用
     */
    void changeStatus(Long id, Integer targetStatus);

    /**
     * 删除没有任何已发布版本的 Agent 定义。
     *
     * @param id Agent定义ID
     */
    void deleteDefinition(Long id);
}
