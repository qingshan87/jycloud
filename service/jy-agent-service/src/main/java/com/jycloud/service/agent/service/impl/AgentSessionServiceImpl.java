package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentSessionCreateDTO;
import com.jycloud.api.agent.dto.AgentSessionQueryDTO;
import com.jycloud.api.agent.entity.AgentDefinition;
import com.jycloud.api.agent.entity.AgentProject;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.vo.AgentAvailableVO;
import com.jycloud.api.agent.vo.AgentSessionPageVO;
import com.jycloud.api.agent.vo.AgentSessionVO;
import com.jycloud.api.agent.vo.AgentVersionToolVO;
import com.jycloud.service.agent.repository.mapper.AgentDefinitionMapper;
import com.jycloud.service.agent.repository.mapper.AgentSessionMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.service.AgentAccessGrantService;
import com.jycloud.service.agent.service.AgentProjectService;
import com.jycloud.service.agent.service.AgentSessionService;
import com.jycloud.service.agent.service.AgentVersionToolService;
import io.agentscope.core.state.AgentStateStore;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Agent 会话生命周期业务实现。
 *
 * <p>调用链：AgentSessionController → 本类 → 授权服务、Agent 定义/版本、项目、
 * 会话 Mapper 和 Redis AgentState。会话创建时固化 Agent 版本；之后只能由本人
 * 查看、重命名、结束、归档和删除。</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgentSessionServiceImpl extends ServiceImpl<AgentSessionMapper, AgentSession> implements AgentSessionService {

    private final AgentAccessGrantService accessGrantService;
    private final AgentDefinitionMapper definitionMapper;
    private final AgentVersionMapper versionMapper;
    private final AgentVersionToolService versionToolService;
    private final AgentStateStore agentStateStore;
    private final AgentProjectService projectService;

    /**
     * 创建普通或项目会话。
     *
     * <p>先校验 Agent 当前可用；projectId 非空时再校验项目属于当前用户且启用。
     * Agent 版本取当前发布版本，创建后不再随新发布变化。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public AgentSessionVO createOrdinarySession(AgentSessionCreateDTO dto) {
        AgentAvailableVO available = accessGrantService.getAvailableDetail(dto.getAgentId());
        if (!Boolean.TRUE.equals(available.getAvailable())) {
            throw new SysException(StringUtils.defaultIfBlank(
                    available.getUnavailableReason(), "Agent当前不可用"));
        }

        AgentDefinition definition = definitionMapper.selectById(available.getId());
        AgentVersion version = versionMapper.selectById(available.getAgentVersionId());
        if (definition == null || version == null) {
            throw new SysException("Agent当前发布版本不存在");
        }
        AgentProject project = dto.getProjectId() == null
                ? null
                : projectService.requireOwnedProject(dto.getProjectId());
        if (project != null
                && !AgentConstant.AGENT_PROJECT_STATUS_ENABLED.equals(project.getStatus())) {
            throw new SysException("项目已停用，不能创建会话");
        }

        AgentSession session = new AgentSession();
        session.setUserId(currentUserId());
        session.setAgentId(definition.getId());
        session.setAgentVersionId(version.getId());
        session.setProjectId(project == null ? null : project.getId());
        session.setTitle("新会话");
        session.setStatus(AgentConstant.AGENT_SESSION_STATUS_RUNNING);
        if (!this.save(session)) {
            throw new SysException("创建Agent会话失败");
        }
        return toSessionVO(session, version, project == null ? null : project.getProjectName());
    }

    /**
     * 查询当前用户本人的会话详情和固定版本信息。
     */
    @Override
    public AgentSessionVO getOwnedSession(Long sessionId) {
        AgentSession session = requireOwnedSession(sessionId);
        AgentDefinition definition = definitionMapper.selectById(session.getAgentId());
        AgentVersion version = versionMapper.selectById(session.getAgentVersionId());
        if (version == null) {
            throw new SysException("会话关联的Agent版本不存在");
        }
        return toSessionVO(session, version, resolveProjectName(session.getProjectId()));
    }

    /**
     * 修改当前用户本人的会话标题。
     *
     * <p>标题只影响展示，不改 Agent 版本、消息、项目归属和运行记录。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void renameOwnedSession(Long sessionId, String title) {
        AgentSession session = requireOwnedSession(sessionId);
        String normalizedTitle = StringUtils.trimToNull(title);
        if (normalizedTitle == null) {
            throw new SysException("会话标题不能为空");
        }
        if (normalizedTitle.length() > 100) {
            throw new SysException("会话标题不能超过100个字符");
        }
        session.setTitle(normalizedTitle);
        session.setUpdateUid(currentUserId());
        session.setUpdateTime(LocalDateTime.now());
        if (!this.updateById(session)) {
            throw new SysException("重命名会话失败");
        }
    }

    /**
     * 分页查询当前用户本人的会话，并批量补充版本快照和项目名称。
     */
    @Override
    public IPage<AgentSessionPageVO> pageOwnedSessions(AgentSessionQueryDTO query) {
        AgentSessionQueryDTO request = query == null ? new AgentSessionQueryDTO() : query;
        int pageNum = Math.max(request.getPageNum(), 1);
        int pageSize = Math.min(Math.max(request.getPageSize(), 1), 100);
        String keyword = StringUtils.trimToNull(request.getKeyword());
        Integer sessionScope = request.getSessionScope();
        if (sessionScope != null
                && !AgentConstant.AGENT_SESSION_SCOPE_PROJECT.equals(sessionScope)
                && !AgentConstant.AGENT_SESSION_SCOPE_ORDINARY.equals(sessionScope)) {
            throw new SysException("会话范围不正确");
        }
        IPage<AgentSession> page = this.page(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<AgentSession>()
                        .eq(AgentSession::getUserId, currentUserId())
                        .eq(request.getStatus() != null, AgentSession::getStatus, request.getStatus())
                        .eq(request.getAgentId() != null, AgentSession::getAgentId, request.getAgentId())
                        .eq(request.getProjectId() != null, AgentSession::getProjectId, request.getProjectId())
                        .isNotNull(AgentConstant.AGENT_SESSION_SCOPE_PROJECT.equals(sessionScope),
                                AgentSession::getProjectId)
                        .isNull(AgentConstant.AGENT_SESSION_SCOPE_ORDINARY.equals(sessionScope),
                                AgentSession::getProjectId)
                        .like(keyword != null, AgentSession::getTitle, keyword)
                        .orderByDesc(AgentSession::getLastMessageAt)
                        .orderByDesc(AgentSession::getCreateTime));

        List<Long> versionIds = page.getRecords().stream()
                .map(AgentSession::getAgentVersionId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<Long, AgentVersion> versionMap = versionIds.isEmpty()
                ? Map.of()
                : versionMapper.selectBatchIds(versionIds).stream()
                        .collect(Collectors.toMap(
                                AgentVersion::getId,
                                Function.identity(),
                                (left, right) -> left));
        Set<Long> projectIds = page.getRecords().stream()
                .map(AgentSession::getProjectId)
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, String> projectNameMap = projectIds.stream()
                .map(projectId -> Map.entry(projectId, resolveProjectName(projectId)))
                .filter(entry -> entry.getValue() != null)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
        return page.convert(session -> toPageVO(
                session,
                versionMap.get(session.getAgentVersionId()),
                projectNameMap.get(session.getProjectId())));
    }

    /**
     * 结束会话；结束后只允许查看历史，不允许继续发送消息。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void closeOwnedSession(Long sessionId) {
        AgentSession session = requireOwnedSession(sessionId);
        if (AgentConstant.AGENT_SESSION_STATUS_ARCHIVED.equals(session.getStatus())) {
            throw new SysException("已归档会话不能结束");
        }
        if (AgentConstant.AGENT_SESSION_STATUS_CLOSED.equals(session.getStatus())) {
            return;
        }
        session.setStatus(AgentConstant.AGENT_SESSION_STATUS_CLOSED);
        session.setClosedAt(LocalDateTime.now());
        if (!this.updateById(session)) {
            throw new SysException("结束会话失败");
        }
    }

    /**
     * 归档会话；归档后只保留历史查看能力。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archiveOwnedSession(Long sessionId) {
        AgentSession session = requireOwnedSession(sessionId);
        if (AgentConstant.AGENT_SESSION_STATUS_ARCHIVED.equals(session.getStatus())) {
            return;
        }
        session.setStatus(AgentConstant.AGENT_SESSION_STATUS_ARCHIVED);
        if (session.getClosedAt() == null) {
            session.setClosedAt(LocalDateTime.now());
        }
        if (!this.updateById(session)) {
            throw new SysException("归档会话失败");
        }
    }

    /**
     * 删除当前用户本人的会话并清理 Redis AgentState。
     *
     * <p>Redis 清理失败只记录告警，最终由 TTL 清理，不回滚已删除的会话记录。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteOwnedSession(Long sessionId) {
        AgentSession session = requireOwnedSession(sessionId);
        if (!this.removeById(sessionId)) {
            throw new SysException("删除会话失败");
        }
        try {
            agentStateStore.delete(
                    session.getTenantId() + ":" + session.getUserId(),
                    String.valueOf(sessionId));
        } catch (Exception e) {
            log.warn("删除会话AgentState失败，将由TTL自动清理, sessionId={}, errorType={}",
                    sessionId, e.getClass().getSimpleName());
        }
    }

    /**
     * 读取并校验会话属于当前用户；不存在或越权统一 fail closed。
     */
    private AgentSession requireOwnedSession(Long sessionId) {
        AgentSession session = sessionId == null ? null : this.getById(sessionId);
        if (session == null || !currentUserId().equals(session.getUserId())) {
            throw new SysException("会话不存在或无权访问");
        }
        return session;
    }

    private static AgentSessionPageVO toPageVO(
            AgentSession session, AgentVersion version, String projectName) {
        AgentSessionPageVO vo = new AgentSessionPageVO();
        vo.setId(session.getId());
        vo.setAgentId(session.getAgentId());
        vo.setAgentVersionId(session.getAgentVersionId());
        vo.setTitle(session.getTitle());
        vo.setStatus(session.getStatus());
        vo.setProjectId(session.getProjectId());
        vo.setProjectName(projectName);
        vo.setLastMessageAt(session.getLastMessageAt());
        vo.setClosedAt(session.getClosedAt());
        vo.setCreateTime(session.getCreateTime());
        if (version != null) {
            vo.setAgentName(version.getAgentNameSnapshot());
            vo.setAgentIcon(version.getIconSnapshot());
            vo.setVersionNo(version.getVersionNo());
            vo.setModelName(version.getModelName());
        }
        return vo;
    }

    private AgentSessionVO toSessionVO(
            AgentSession session, AgentVersion version, String projectName) {
        AgentSessionVO vo = new AgentSessionVO();
        vo.setId(session.getId());
        vo.setAgentId(session.getAgentId());
        vo.setAgentVersionId(session.getAgentVersionId());
        vo.setAgentName(version.getAgentNameSnapshot());
        vo.setAgentIcon(version.getIconSnapshot());
        vo.setVersionNo(version.getVersionNo());
        vo.setModelName(version.getModelName());
        vo.setTitle(session.getTitle());
        vo.setStatus(session.getStatus());
        vo.setProjectId(session.getProjectId());
        vo.setProjectName(projectName);
        vo.setWelcomeMessage(version.getWelcomeMessage());
        vo.setSuggestedPrompts(version.getSuggestedPrompts());
        List<AgentVersionToolVO> tools = versionToolService.listByVersionId(version.getId());
        vo.setTools(tools == null ? List.of() : tools);
        vo.setLastMessageAt(session.getLastMessageAt());
        vo.setCreateTime(session.getCreateTime());
        return vo;
    }

    /**
     * 项目名称仅用于展示，项目不存在或异常时不影响会话主体读取。
     */
    private String resolveProjectName(Long projectId) {
        if (projectId == null) {
            return null;
        }
        try {
            AgentProject project = projectService.requireOwnedProject(projectId);
            return project.getProjectName();
        } catch (SysException e) {
            log.warn("会话关联项目不可用，项目名称将留空, projectId={}, error={}",
                    projectId, e.getMessage());
            return null;
        }
    }

    private static Long currentUserId() {
        try {
            return Long.valueOf(UserContext.getUserId());
        } catch (Exception e) {
            throw new SysException("无法获取当前用户");
        }
    }
}
