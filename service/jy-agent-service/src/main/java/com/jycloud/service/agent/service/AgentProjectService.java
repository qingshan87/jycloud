package com.jycloud.service.agent.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.agent.dto.AgentProjectFormDTO;
import com.jycloud.api.agent.dto.AgentProjectQueryDTO;
import com.jycloud.api.agent.entity.AgentProject;
import com.jycloud.api.agent.vo.AgentProjectVO;

/**
 * 用户个人项目服务契约。
 *
 * <p>所有读写都按 tenantId + userId 隔离；创建项目会话和删除项目时由上层
 * Service 调用本接口进行归属与状态校验。</p>
 */
public interface AgentProjectService extends IService<AgentProject> {

    /**
     * 分页查询当前用户本人项目。
     */
    IPage<AgentProjectVO> pageOwnedProjects(AgentProjectQueryDTO query);

    /**
     * 查询当前用户本人项目详情。
     */
    AgentProjectVO getOwnedProject(Long projectId);

    /**
     * 创建当前用户项目并默认启用。
     *
     * @param dto 项目名称和说明
     * @return 项目ID
     */
    Long createProject(AgentProjectFormDTO dto);

    /**
     * 修改当前用户项目基础信息。
     */
    void updateProject(Long projectId, AgentProjectFormDTO dto);

    /**
     * 启用或停用项目。
     */
    void changeProjectStatus(Long projectId, Integer status);

    /**
     * 删除无会话的项目及其上下文。
     */
    void deleteProject(Long projectId);

    /**
     * 读取当前用户拥有的项目，不存在或越权时抛出业务异常。
     */
    AgentProject requireOwnedProject(Long projectId);

    /**
     * 查询指定用户拥有的项目。
     *
     * <p>供异步工具执行等无法依赖线程用户上下文的场景使用。</p>
     */
    AgentProject requireOwnedProject(Long projectId, Long userId);
}
