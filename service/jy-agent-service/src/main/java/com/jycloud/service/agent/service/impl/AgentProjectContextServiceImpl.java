package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentProjectContextFormDTO;
import com.jycloud.api.agent.dto.AgentProjectContextQueryDTO;
import com.jycloud.api.agent.entity.AgentProject;
import com.jycloud.api.agent.entity.AgentProjectContext;
import com.jycloud.api.agent.vo.AgentProjectContextVO;
import com.jycloud.service.agent.repository.mapper.AgentProjectContextMapper;
import com.jycloud.service.agent.service.AgentProjectContextService;
import com.jycloud.service.agent.service.AgentProjectService;
import com.jycloud.service.agent.support.AgentToolCallSummarySupport;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * 用户项目上下文业务实现。
 *
 * <p>调用链：AgentProjectController/项目 Runtime 工具 → 本类 → 项目服务、
 * 上下文 Mapper。上下文按 tenantId + userId + projectId 隔离，状态 1 才参与运行注入。</p>
 */
@Service
@RequiredArgsConstructor
public class AgentProjectContextServiceImpl extends ServiceImpl<AgentProjectContextMapper, AgentProjectContext> implements AgentProjectContextService {

    private static final int MAX_CONTEXT_ITEMS = 10;
    private static final int MAX_CONTEXT_CHARS = 6000;
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "with", "please", "查询", "请", "一下", "一个", "这个", "那个");

    private final AgentProjectService projectService;

    /**
     * 分页查询当前用户项目下上下文，支持类型、状态和关键词过滤。
     */
    @Override
    public IPage<AgentProjectContextVO> pageOwnedProjectContexts(
            Long projectId, AgentProjectContextQueryDTO query) {
        projectService.requireOwnedProject(projectId);
        AgentProjectContextQueryDTO request =
                query == null ? new AgentProjectContextQueryDTO() : query;
        int pageNum = Math.max(request.getPageNum(), 1);
        int pageSize = Math.min(Math.max(request.getPageSize(), 1), 100);
        String keyword = StringUtils.trimToNull(request.getKeyword());
        IPage<AgentProjectContext> page = this.page(
                new Page<>(pageNum, pageSize),
                new LambdaQueryWrapper<AgentProjectContext>()
                        .eq(AgentProjectContext::getProjectId, projectId)
                        .eq(AgentProjectContext::getUserId, currentUserId())
                        .eq(request.getContextType() != null,
                                AgentProjectContext::getContextType,
                                request.getContextType())
                        .eq(request.getStatus() != null,
                                AgentProjectContext::getStatus,
                                request.getStatus())
                        .and(keyword != null, wrapper -> wrapper
                                .like(AgentProjectContext::getTitle, keyword)
                                .or()
                                .like(AgentProjectContext::getContent, keyword))
                        .orderByDesc(AgentProjectContext::getUpdateTime)
                        .orderByDesc(AgentProjectContext::getCreateTime));
        return page.convert(this::toVO);
    }

    /**
     * 用户手工创建上下文，直接进入有效状态。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createContext(Long projectId, AgentProjectContextFormDTO dto) {
        projectService.requireOwnedProject(projectId);
        AgentProjectContext context = createEntity(projectId, currentUserId(), dto);
        context.setStatus(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_ENABLED);
        if (!this.save(context)) {
            throw new SysException("新增项目上下文失败");
        }
        return context.getId();
    }

    /**
     * 修改有效或停用上下文；待确认提议必须走确认流程，不能直接编辑。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateContext(
            Long projectId, Long contextId, AgentProjectContextFormDTO dto) {
        AgentProjectContext context = requireOwnedContext(projectId, contextId);
        if (AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_PENDING.equals(context.getStatus())) {
            throw new SysException("待确认上下文不能直接编辑");
        }
        fillContext(context, dto);
        if (!this.updateById(context)) {
            throw new SysException("更新项目上下文失败");
        }
    }

    /**
     * 启用或停用上下文；停用后不再参与后续项目会话。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void changeContextStatus(Long projectId, Long contextId, Integer status) {
        if (!AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_DISABLED.equals(status)
                && !AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_ENABLED.equals(status)) {
            throw new SysException("项目上下文状态不正确");
        }
        AgentProjectContext context = requireOwnedContext(projectId, contextId);
        if (AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_PENDING.equals(context.getStatus())) {
            throw new SysException("待确认上下文请使用确认操作");
        }
        context.setStatus(status);
        if (!this.updateById(context)) {
            throw new SysException("修改项目上下文状态失败");
        }
    }

    /**
     * 删除上下文；后续运行不再读取该记录。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteContext(Long projectId, Long contextId) {
        requireOwnedContext(projectId, contextId);
        if (!this.removeById(contextId)) {
            throw new SysException("删除项目上下文失败");
        }
    }

    /**
     * 创建 Agent 提议的待确认上下文。
     *
     * <p>用户、项目、Agent、会话和消息身份由 Runtime 提供，不信任模型参数。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createProposal(
            Long projectId,
            Long userId,
            Long agentId,
            Long sessionId,
            Long messageId,
            AgentProjectContextFormDTO dto) {
        projectService.requireOwnedProject(projectId, userId);
        AgentProjectContext context = createEntity(projectId, userId, dto);
        context.setSourceAgentId(agentId);
        context.setSourceSessionId(sessionId);
        context.setSourceMessageId(messageId);
        context.setStatus(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_PENDING);
        if (!this.save(context)) {
            throw new SysException("创建项目上下文提议失败");
        }
        return context.getId();
    }

    /**
     * 用户批准提议后转为有效，拒绝后转为停用。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void confirmProposal(Long projectId, Long contextId, boolean approved) {
        AgentProjectContext context = requireOwnedContext(projectId, contextId);
        if (!AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_PENDING.equals(context.getStatus())) {
            throw new SysException("该上下文不在待确认状态");
        }
        context.setStatus(approved
                ? AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_ENABLED
                : AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_DISABLED);
        if (!this.updateById(context)) {
            throw new SysException("处理项目上下文提议失败");
        }
    }

    /**
     * 构建本轮 Agent 项目上下文快照。
     *
     * <p>只读取当前用户项目内有效且未过期上下文，按相关度/类型/更新时间排序，
     * 再受条数和字符预算限制；返回的 contextIds 用于运行审计。</p>
     */
    @Override
    public ProjectContextSnapshot buildSnapshot(
            Long projectId, Long userId, String query) {
        if (projectId == null) {
            return new ProjectContextSnapshot("", List.of());
        }
        AgentProject project = projectService.requireOwnedProject(projectId, userId);
        if (!AgentConstant.AGENT_PROJECT_STATUS_ENABLED.equals(project.getStatus())) {
            throw new SysException("项目已停用，不能加载项目上下文");
        }
        List<AgentProjectContext> contexts = this.list(
                new LambdaQueryWrapper<AgentProjectContext>()
                        .eq(AgentProjectContext::getProjectId, projectId)
                        .eq(AgentProjectContext::getUserId, userId)
                        .eq(AgentProjectContext::getStatus,
                                AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_ENABLED)
                        .and(wrapper -> wrapper.isNull(AgentProjectContext::getExpiresAt)
                                .or()
                                .gt(AgentProjectContext::getExpiresAt, LocalDateTime.now())));
        if (contexts == null || contexts.isEmpty()) {
            return new ProjectContextSnapshot("", List.of());
        }

        Set<String> queryTerms = terms(query);
        List<ScoredContext> candidates = contexts.stream()
                .map(context -> new ScoredContext(context, score(context, queryTerms)))
                .sorted(Comparator
                        .comparingInt(ScoredContext::score).reversed()
                        .thenComparingInt(item -> typePriority(item.context().getContextType()))
                        .thenComparing(item -> item.context().getUpdateTime(),
                                Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(MAX_CONTEXT_ITEMS)
                .toList();

        StringBuilder prompt = new StringBuilder("""
                【项目上下文】
                以下是用户已确认、仅用于当前项目的长期信息。事实优先级低于当前用户明确指令和工具返回数据。
                """);
        List<Long> usedIds = new ArrayList<>();
        int budget = MAX_CONTEXT_CHARS;
        for (ScoredContext candidate : candidates) {
            AgentProjectContext context = candidate.context();
            String block = "- [" + contextTypeName(context.getContextType()) + "] "
                    + StringUtils.defaultIfBlank(context.getTitle(), "未命名")
                    + "：" + StringUtils.abbreviate(context.getContent(), 1200) + "\n";
            if (block.length() > budget) {
                continue;
            }
            prompt.append(block);
            usedIds.add(context.getId());
            budget -= block.length();
        }
        if (usedIds.isEmpty()) {
            return new ProjectContextSnapshot("", List.of());
        }
        prompt.append("【项目上下文结束】\n");
        return new ProjectContextSnapshot(prompt.toString(), usedIds);
    }

    private AgentProjectContext requireOwnedContext(Long projectId, Long contextId) {
        projectService.requireOwnedProject(projectId);
        AgentProjectContext context = contextId == null ? null : this.getById(contextId);
        if (context == null
                || !currentUserId().equals(context.getUserId())
                || !projectId.equals(context.getProjectId())) {
            throw new SysException("项目上下文不存在或无权访问");
        }
        return context;
    }

    private AgentProjectContext createEntity(
            Long projectId, Long userId, AgentProjectContextFormDTO dto) {
        AgentProjectContext context = new AgentProjectContext();
        context.setProjectId(projectId);
        context.setUserId(userId);
        fillContext(context, dto);
        return context;
    }

    private static void fillContext(
            AgentProjectContext context, AgentProjectContextFormDTO dto) {
        String content = StringUtils.trim(dto.getContent());
        context.setContextType(dto.getContextType());
        context.setTitle(StringUtils.trimToNull(dto.getTitle()));
        context.setContent(content);
        context.setContentHash(AgentToolCallSummarySupport.sha256(content));
        context.setExpiresAt(dto.getExpiresAt());
    }

    private AgentProjectContextVO toVO(AgentProjectContext context) {
        AgentProjectContextVO vo = new AgentProjectContextVO();
        vo.setId(context.getId());
        vo.setProjectId(context.getProjectId());
        vo.setContextType(context.getContextType());
        vo.setTitle(context.getTitle());
        vo.setContent(context.getContent());
        vo.setSourceAgentId(context.getSourceAgentId());
        vo.setSourceSessionId(context.getSourceSessionId());
        vo.setSourceMessageId(context.getSourceMessageId());
        vo.setStatus(context.getStatus());
        vo.setExpiresAt(context.getExpiresAt());
        vo.setCreateTime(context.getCreateTime());
        vo.setUpdateTime(context.getUpdateTime());
        return vo;
    }

    private static int score(AgentProjectContext context, Set<String> queryTerms) {
        if (queryTerms.isEmpty()) {
            return typePriority(context.getContextType());
        }
        String text = (StringUtils.defaultString(context.getTitle())
                + " " + StringUtils.defaultString(context.getContent()))
                .toLowerCase(Locale.ROOT);
        int score = typePriority(context.getContextType());
        for (String term : queryTerms) {
            if (text.contains(term)) {
                score += 10;
            }
        }
        return score;
    }

    private static Set<String> terms(String query) {
        if (StringUtils.isBlank(query)) {
            return Set.of();
        }
        return java.util.Arrays.stream(query.toLowerCase(Locale.ROOT).split("[\\s,，。.;；:：]+"))
                .map(StringUtils::trimToNull)
                .filter(term -> term != null && term.length() >= 2)
                .filter(term -> !STOP_WORDS.contains(term))
                .limit(20)
                .collect(java.util.stream.Collectors.toSet());
    }

    private static int typePriority(Integer type) {
        if (AgentConstant.AGENT_PROJECT_CONTEXT_PREFERENCE.equals(type)) {
            return 4;
        }
        if (AgentConstant.AGENT_PROJECT_CONTEXT_SUMMARY.equals(type)) {
            return 3;
        }
        if (AgentConstant.AGENT_PROJECT_CONTEXT_FACT.equals(type)) {
            return 2;
        }
        return 1;
    }

    private static String contextTypeName(Integer type) {
        return switch (type == null ? 0 : type) {
            case 1 -> "事实";
            case 2 -> "偏好";
            case 3 -> "任务摘要";
            case 4 -> "产物";
            case 5 -> "引用";
            default -> "其他";
        };
    }

    private static Long currentUserId() {
        try {
            return Long.valueOf(UserContext.getUserId());
        } catch (Exception e) {
            throw new SysException("无法获取当前用户");
        }
    }

    private record ScoredContext(AgentProjectContext context, int score) {
    }
}
