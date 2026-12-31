package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.agent.dto.AgentVersionToolSaveDTO;
import com.jycloud.api.agent.entity.AgentVersionTool;
import com.jycloud.api.agent.vo.AgentToolOptionVO;
import com.jycloud.api.agent.vo.AgentVersionToolVO;

import java.util.List;

/**
 * Agent 版本工具绑定服务。
 */
public interface AgentVersionToolService extends IService<AgentVersionTool> {

    /**
     * 查询当前管理员可绑定的 MCP 工具。
     *
     * @param keyword 工具编码、名称或说明关键字
     * @return 工具选项
     */
    List<AgentToolOptionVO> listAvailableTools(String keyword);

    /**
     * 查询指定版本的已绑定工具。
     *
     * @param versionId Agent版本ID
     * @return 工具绑定
     */
    List<AgentVersionToolVO> listByVersionId(Long versionId);

    /**
     * 覆盖保存指定草稿版本的完整工具绑定。
     *
     * @param dto 保存请求
     */
    void saveBindings(AgentVersionToolSaveDTO dto);

    /**
     * 发布前校验版本绑定的工具仍然存在且当前发布人有权使用。
     *
     * @param versionId Agent版本ID
     */
    void validateBindingsForPublish(Long versionId);

    /**
     * 删除指定版本的工具绑定。
     *
     * @param versionId Agent版本ID
     */
    void deleteByVersionId(Long versionId);

    /**
     * 删除 Agent 所有草稿版本的工具绑定。
     *
     * @param agentId Agent定义ID
     */
    void deleteByAgentDraftVersions(Long agentId);
}
