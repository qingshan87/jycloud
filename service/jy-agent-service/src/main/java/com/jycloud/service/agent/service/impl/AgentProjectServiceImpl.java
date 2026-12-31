package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentProjectFormDTO;
import com.jycloud.api.agent.dto.AgentProjectQueryDTO;
import com.jycloud.api.agent.entity.AgentProject;
import com.jycloud.api.agent.entity.AgentProjectContext;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.vo.AgentProjectVO;
import com.jycloud.service.agent.repository.mapper.AgentProjectContextMapper;
import com.jycloud.service.agent.repository.mapper.AgentProjectMapper;
import com.jycloud.service.agent.repository.mapper.AgentSessionMapper;
import com.jycloud.service.agent.service.AgentProjectService;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * 用户个人项目业务实现。
 *
 * <p>调用链：AgentProjectController/AgentSessionService → 本类 → 项目和会话 Mapper。
 * 项目按 tenantId + userId 隔离；存在会话的项目禁止删除。</p>
 */
@Service
@RequiredArgsConstructor
public class AgentProjectServiceImpl extends ServiceImpl<AgentProjectMapper, AgentProject> implements AgentProjectService {

    private final AgentProjectContextMapper contextMapper;
    private final AgentSessionMapper sessionMapper;

    /**
     * 分页查询当前用户本人的项目，并计算有效上下文和项目会话摘要。
     */
    @Override
    public IPage<AgentProjectVO> pageOwnedProjects(AgentProjectQueryDTO query) {
        AgentProjectQueryDTO request = query == null ? new AgentProjectQueryDTO() : query;
        int pageNum = Math.max(request.getPageNum(), 1);
        int pageSize = Math.min(Math.max(request.getPageSize(), 1), 100);
        String keyword = StringUtils.trimToNull(request.getKeyword());
        IPage<AgentProject> page = this.page(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<AgentProject>()
                        .eq(AgentProject::getUserId, currentUserId())
                        .eq(request.getStatus() != null, AgentProject::getStatus, request.getStatus())
                        .like(keyword != null, AgentProject::getProjectName, keyword)
                        .orderByDesc(AgentProject::getUpdateTime)
                        .orderByDesc(AgentProject::getCreateTime));
        return page.convert(this::toVO);
    }

    /**
     * 查询当前用户本人的项目详情。
     */
    @Override
    public AgentProjectVO getOwnedProject(Long projectId) {
        return toVO(requireOwnedProject(projectId));
    }

    /**
     * 创建当前用户的启用项目；负责人固定来自登录上下文。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProject(AgentProjectFormDTO dto) {
        AgentProject project = new AgentProject();
        project.setUserId(currentUserId());
        project.setProjectName(StringUtils.trim(dto.getProjectName()));
        project.setDescription(StringUtils.trimToNull(dto.getDescription()));
        project.setStatus(AgentConstant.AGENT_PROJECT_STATUS_ENABLED);
        if (!this.save(project)) {
            throw new SysException("创建项目失败");
        }
        return project.getId();
    }

    /**
     * 修改项目名称和说明。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateProject(Long projectId, AgentProjectFormDTO dto) {
        AgentProject project = requireOwnedProject(projectId);
        project.setProjectName(StringUtils.trim(dto.getProjectName()));
        project.setDescription(StringUtils.trimToNull(dto.getDescription()));
        if (!this.updateById(project)) {
            throw new SysException("更新项目失败");
        }
    }

    /**
     * 启用或停用项目；停用后不能创建新项目会话，也不能加载项目上下文。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeProjectStatus(Long projectId, Integer status) {
        if (!AgentConstant.AGENT_PROJECT_STATUS_DISABLED.equals(status)
                && !AgentConstant.AGENT_PROJECT_STATUS_ENABLED.equals(status)) {
            throw new SysException("项目状态不正确");
        }
        AgentProject project = requireOwnedProject(projectId);
        project.setStatus(status);
        if (!this.updateById(project)) {
            throw new SysException("修改项目状态失败");
        }
    }

    /**
     * 删除项目及其上下文；存在项目会话时拒绝删除，避免历史会话失去归属。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteProject(Long projectId) {
        requireOwnedProject(projectId);
        Long sessionCount = sessionMapper.selectCount(
                new LambdaQueryWrapper<AgentSession>()
                        .eq(AgentSession::getProjectId, projectId)
                        .eq(AgentSession::getUserId, currentUserId()));
        if (sessionCount != null && sessionCount > 0) {
            throw new SysException("项目存在会话，不能删除；请先归档或处理项目会话");
        }
        contextMapper.delete(new LambdaQueryWrapper<AgentProjectContext>()
                .eq(AgentProjectContext::getProjectId, projectId)
                .eq(AgentProjectContext::getUserId, currentUserId()));
        if (!this.removeById(projectId)) {
            throw new SysException("删除项目失败");
        }
    }

    /**
     * 按当前登录用户读取项目。
     */
    @Override
    public AgentProject requireOwnedProject(Long projectId) {
        return requireOwnedProject(projectId, currentUserId());
    }

    /**
     * 按显式用户读取项目，供异步 Runtime/工具等已捕获可信身份的场景使用。
     */
    @Override
    public AgentProject requireOwnedProject(Long projectId, Long userId) {
        if (userId == null) {
            throw new SysException("无法获取当前用户");
        }
        AgentProject project = projectId == null ? null : this.getById(projectId);
        if (project == null || !userId.equals(project.getUserId())) {
            throw new SysException("项目不存在或无权访问");
        }
        return project;
    }

    private AgentProjectVO toVO(AgentProject project) {
        AgentProjectVO vo = new AgentProjectVO();
        vo.setId(project.getId());
        vo.setProjectName(project.getProjectName());
        vo.setDescription(project.getDescription());
        vo.setStatus(project.getStatus());
        vo.setCreateTime(project.getCreateTime());
        vo.setUpdateTime(project.getUpdateTime());
        vo.setContextCount(contextMapper.selectCount(
                new LambdaQueryWrapper<AgentProjectContext>()
                        .eq(AgentProjectContext::getProjectId, project.getId())
                        .eq(AgentProjectContext::getUserId, project.getUserId())
                        .eq(AgentProjectContext::getStatus,
                                AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_ENABLED)
                        .and(wrapper -> wrapper.isNull(AgentProjectContext::getExpiresAt)
                                .or()
                                .gt(AgentProjectContext::getExpiresAt,
                                        java.time.LocalDateTime.now()))));
        vo.setSessionCount(sessionMapper.selectCount(
                new LambdaQueryWrapper<AgentSession>()
                        .eq(AgentSession::getProjectId, project.getId())
                        .eq(AgentSession::getUserId, project.getUserId())));
        vo.setRunningSessionCount(sessionMapper.selectCount(
                new LambdaQueryWrapper<AgentSession>()
                        .eq(AgentSession::getProjectId, project.getId())
                        .eq(AgentSession::getUserId, project.getUserId())
                        .eq(AgentSession::getStatus, AgentConstant.AGENT_SESSION_STATUS_RUNNING)));
        List<AgentSession> latestSessions = sessionMapper.selectPage(
                new Page<>(1, 1),
                new LambdaQueryWrapper<AgentSession>()
                        .eq(AgentSession::getProjectId, project.getId())
                        .eq(AgentSession::getUserId, project.getUserId())
                        .orderByDesc(AgentSession::getLastMessageAt)
                        .orderByDesc(AgentSession::getCreateTime))
                .getRecords();
        if (!latestSessions.isEmpty()) {
            AgentSession latest = latestSessions.getFirst();
            vo.setLastMessageAt(latest.getLastMessageAt() == null
                    ? latest.getCreateTime()
                    : latest.getLastMessageAt());
        }
        return vo;
    }

    private static Long currentUserId() {
        try {
            return Long.valueOf(UserContext.getUserId());
        } catch (Exception e) {
            throw new SysException("无法获取当前用户");
        }
    }
}
