package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.agent.dto.AgentVersionPublishDTO;
import com.jycloud.api.agent.dto.AgentVersionQueryDTO;
import com.jycloud.api.agent.dto.AgentVersionSaveDTO;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.vo.AgentVersionVO;

/**
 * Agent 版本服务。
 */
public interface AgentVersionService extends IService<AgentVersion> {

    /**
     * 分页查询 Agent 版本。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    IPage<AgentVersionVO> pageByCondition(AgentVersionQueryDTO query);

    /**
     * 查询版本详情。
     *
     * @param id 版本ID
     * @return 版本详情
     */
    AgentVersionVO getDetail(Long id);

    /**
     * 保存当前草稿；没有草稿时创建新版本号。
     *
     * @param dto 保存请求
     * @return 版本ID
     */
    Long saveDraft(AgentVersionSaveDTO dto);

    /**
     * 删除指定 Agent 当前草稿，不影响当前发布和历史发布版本。
     *
     * @param agentId Agent定义ID
     */
    void deleteDraft(Long agentId);

    /**
     * 发布草稿版本，原当前发布版本转为历史发布。
     *
     * @param dto 发布请求
     */
    void publish(AgentVersionPublishDTO dto);
}
