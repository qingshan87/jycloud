package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.agent.dto.AgentModelConfigQueryDTO;
import com.jycloud.api.agent.dto.AgentModelConfigSaveDTO;
import com.jycloud.api.agent.dto.AgentModelTestQueryDTO;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentModelTest;
import com.jycloud.api.agent.vo.AgentModelConfigAffectedAgentVO;
import com.jycloud.api.agent.vo.AgentModelTestResultVO;

import java.util.List;

/**
 * 租户模型接入配置服务。
 */
public interface AgentModelConfigService extends IService<AgentModelConfig> {

    /**
     * 分页查询模型接入配置。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    IPage<AgentModelConfig> pageByCondition(AgentModelConfigQueryDTO query);

    /**
     * 获取模型接入配置详情。
     *
     * @param id 配置 ID
     * @return 配置实体
     */
    AgentModelConfig getDetail(Long id);

    /**
     * 新增模型接入配置。
     *
     * @param dto 保存请求
     * @return 新配置 ID
     */
    Long createModelConfig(AgentModelConfigSaveDTO dto);

    /**
     * 修改模型接入配置，API Key 留空时保持原值。
     *
     * @param id 配置 ID
     * @param dto 保存请求
     */
    void updateModelConfig(Long id, AgentModelConfigSaveDTO dto);

    /**
     * 发布或停用模型接入配置。
     *
     * @param id 配置 ID
     * @param targetStatus 目标状态 1=发布 2=停用
     */
    void changeStatus(Long id, Integer targetStatus);

    /**
     * 删除未被 Agent 版本引用的模型接入配置。
     *
     * @param id 配置 ID
     */
    void deleteModelConfig(Long id);

    /**
     * 查询当前可用于新 Agent 版本绑定的已发布配置。
     *
     * <p>已发布但凭证过期的配置仍可由历史版本引用，但不会出现在新绑定选项中。
     *
     * @return 可绑定的已发布配置
     */
    List<AgentModelConfig> listPublished();

    /**
     * 查询引用指定模型接入配置的 Agent 版本。
     *
     * @param id 配置 ID
     * @return 受影响 Agent 版本清单
     */
    List<AgentModelConfigAffectedAgentVO> listAffectedAgents(Long id);

    /**
     * 测试模型连接并记录测试结果。
     *
     * @param id 配置 ID
     * @param modelName 模型名称
     * @return 本次测试结果
     */
    AgentModelTestResultVO testConnection(Long id, String modelName);

    /**
     * 分页查询模型连接测试记录。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    IPage<AgentModelTest> pageTestRecords(AgentModelTestQueryDTO query);
}
