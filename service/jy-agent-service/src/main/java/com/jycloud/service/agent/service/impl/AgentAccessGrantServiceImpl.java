package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentAccessGrantSaveDTO;
import com.jycloud.api.agent.dto.AgentAvailableQueryDTO;
import com.jycloud.api.agent.entity.AgentAccessGrant;
import com.jycloud.api.agent.entity.AgentDefinition;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.vo.AgentAccessGrantVO;
import com.jycloud.api.agent.vo.AgentAvailableVO;
import com.jycloud.api.agent.vo.AgentGrantOverviewVO;
import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.client.IUserShiroClient;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.api.user.vo.DeptVO;
import com.jycloud.api.user.vo.RoleVO;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.service.agent.repository.mapper.AgentDefinitionMapper;
import com.jycloud.service.agent.repository.mapper.AgentAccessGrantMapper;
import com.jycloud.service.agent.repository.mapper.AgentModelConfigMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.service.AgentAccessGrantService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Agent 可见范围和授权业务实现。
 *
 * <p>调用链：Agent 授权/可用列表/会话服务 → 本类 → Agent 定义、版本、模型配置、
 * 授权表以及用户、角色、部门查询。可用性取发布状态、使用权限、可见范围和模型状态的交集。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentAccessGrantServiceImpl extends ServiceImpl<AgentAccessGrantMapper, AgentAccessGrant> implements AgentAccessGrantService {

    private final AgentDefinitionMapper definitionMapper;
    private final AgentVersionMapper versionMapper;
    private final AgentModelConfigMapper modelConfigMapper;
    private final IUserClient userClient;
    private final IUserShiroClient userShiroClient;

    /**
     * 查询 Agent 当前访问模式和授权对象名称，供管理端展示授权清单。
     */
    @Override
    public AgentGrantOverviewVO getOverview(Long agentId) {
        AgentDefinition agent = requireAgent(agentId);
        List<AgentAccessGrant> grants = listActiveGrants(agentId);
        Map<Long, String> subjectNameMap = loadSubjectNames(grants);
        List<AgentAccessGrantVO> grantVOs = grants.stream().map(grant -> {
            AgentAccessGrantVO vo = AgentAccessGrantVO.from(grant);
            vo.setSubjectName(subjectNameMap.getOrDefault(
                    grant.getSubjectId(), String.valueOf(grant.getSubjectId())));
            return vo;
        }).toList();

        AgentGrantOverviewVO overview = new AgentGrantOverviewVO();
        overview.setAgentId(agent.getId());
        overview.setAccessMode(agent.getAccessMode());
        overview.setGrants(grantVOs);
        return overview;
    }

    /**
     * 批量新增用户、角色或部门授权。
     *
     * <p>先校验全部授权对象属于当前租户，再逐项写入，避免产生非法部分数据。</p>
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addGrants(AgentAccessGrantSaveDTO dto) {
        requireAgent(dto.getAgentId());
        List<Long> subjectIds = normalizeSubjectIds(dto.getSubjectIds());
        validateSubjects(dto.getSubjectType(), subjectIds);

        Set<Long> existing = listActiveGrants(dto.getAgentId(), dto.getSubjectType()).stream()
                .map(AgentAccessGrant::getSubjectId)
                .collect(Collectors.toSet());
        for (Long subjectId : subjectIds) {
            if (existing.contains(subjectId)) {
                continue;
            }
            AgentAccessGrant grant = new AgentAccessGrant();
            grant.setAgentId(dto.getAgentId());
            grant.setSubjectType(dto.getSubjectType());
            grant.setSubjectId(subjectId);
            if (!this.save(grant)) {
                throw new SysException("保存Agent授权失败");
            }
        }
    }

    /**
     * 批量撤销授权；后续可用性查询和会话运行会立即使用新的授权关系。
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void removeGrants(AgentAccessGrantSaveDTO dto) {
        requireAgent(dto.getAgentId());
        List<Long> subjectIds = normalizeSubjectIds(dto.getSubjectIds());
        this.remove(new LambdaQueryWrapper<AgentAccessGrant>()
                .eq(AgentAccessGrant::getAgentId, dto.getAgentId())
                .eq(AgentAccessGrant::getSubjectType, dto.getSubjectType())
                .in(AgentAccessGrant::getSubjectId, subjectIds));
    }

    /**
     * 分页查询当前用户可使用的 Agent。
     *
     * <p>先筛选当前租户已发布 Agent，再计算公开/授权可见性和模型不可用原因，
     * 最后在内存分页。</p>
     */
    @Override
    public IPage<AgentAvailableVO> pageAvailable(AgentAvailableQueryDTO query) {
        AgentAvailableQueryDTO safeQuery = query == null ? new AgentAvailableQueryDTO() : query;
        LambdaQueryWrapper<AgentDefinition> wrapper = new LambdaQueryWrapper<AgentDefinition>()
                .eq(AgentDefinition::getStatus, AgentConstant.AGENT_STATUS_PUBLISHED)
                .orderByAsc(AgentDefinition::getSort)
                .orderByAsc(AgentDefinition::getAgentName);
        String keyword = StringUtils.trimToNull(safeQuery.getKeyword());
        if (keyword != null) {
            wrapper.and(item -> item.like(AgentDefinition::getAgentCode, keyword)
                    .or().like(AgentDefinition::getAgentName, keyword)
                    .or().like(AgentDefinition::getDescription, keyword));
        }
        List<AgentDefinition> candidates = definitionMapper.selectList(wrapper);
        if (candidates.isEmpty()) {
            return new Page<>(safeQuery.getPageNum(), safeQuery.getPageSize(), 0);
        }

        AvailableContext context = loadAvailableContext(candidates);
        List<AgentAvailableVO> available = candidates.stream()
                .filter(agent -> canAccess(agent, context))
                .map(agent -> toAvailableVO(agent, context))
                .toList();

        int pageSize = Math.max(1, safeQuery.getPageSize());
        int pageNum = Math.max(1, safeQuery.getPageNum());
        int from = Math.min((pageNum - 1) * pageSize, available.size());
        int to = Math.min(from + pageSize, available.size());
        Page<AgentAvailableVO> page = new Page<>(pageNum, pageSize, available.size());
        page.setRecords(new ArrayList<>(available.subList(from, to)));
        return page;
    }

    /**
     * 查询单个 Agent 对当前用户的可用性和不可用原因。
     */
    @Override
    public AgentAvailableVO getAvailableDetail(Long agentId) {
        AgentDefinition agent = requireAgent(agentId);
        if (!AgentConstant.AGENT_STATUS_PUBLISHED.equals(agent.getStatus())) {
            AgentAvailableVO vo = new AgentAvailableVO();
            vo.setId(agent.getId());
            vo.setAgentCode(agent.getAgentCode());
            vo.setAgentName(agent.getAgentName());
            vo.setDescription(agent.getDescription());
            vo.setIcon(agent.getIcon());
            vo.setAvailable(false);
            vo.setUnavailableReason("Agent尚未发布或已停用");
            return vo;
        }

        AvailableContext context = loadAvailableContext(List.of(agent));
        if (!canAccess(agent, context)) {
            throw new SysException("当前用户无权使用该Agent");
        }
        return toAvailableVO(agent, context);
    }

    /**
     * 会话创建和发送消息前的 Agent 权限闸门。
     *
     * <p>这里只校验 Agent 发布状态和可见范围；会话固定版本、模型和工具状态由
     * Runtime 继续校验。</p>
     */
    @Override
    public void assertCanUseAgent(Long agentId) {
        AgentDefinition agent = requireAgent(agentId);
        if (!AgentConstant.AGENT_STATUS_PUBLISHED.equals(agent.getStatus())) {
            throw new SysException("Agent尚未发布或已停用");
        }
        if (AgentConstant.AGENT_ACCESS_MODE_PUBLIC.equals(agent.getAccessMode())) {
            return;
        }
        AvailableContext context = loadAvailableContext(List.of(agent));
        if (!canAccess(agent, context)) {
            throw new SysException("当前用户无权使用该Agent");
        }
    }

    private AgentDefinition requireAgent(Long agentId) {
        AgentDefinition agent = agentId == null ? null : definitionMapper.selectById(agentId);
        if (agent == null) {
            throw new SysException("Agent不存在");
        }
        return agent;
    }

    private List<AgentAccessGrant> listActiveGrants(Long agentId) {
        return this.list(new LambdaQueryWrapper<AgentAccessGrant>()
                .eq(AgentAccessGrant::getAgentId, agentId)
                .orderByAsc(AgentAccessGrant::getSubjectType)
                .orderByAsc(AgentAccessGrant::getSubjectId));
    }

    private List<AgentAccessGrant> listActiveGrants(Long agentId, Integer subjectType) {
        return this.list(new LambdaQueryWrapper<AgentAccessGrant>()
                .eq(AgentAccessGrant::getAgentId, agentId)
                .eq(AgentAccessGrant::getSubjectType, subjectType));
    }

    /**
     * 批量加载可用性判断所需数据，避免逐 Agent 查询版本、公开范围和模型配置。
     */
    private AvailableContext loadAvailableContext(List<AgentDefinition> agents) {
        List<Long> agentIds = agents.stream().map(AgentDefinition::getId).toList();
        List<AgentAccessGrant> grants = this.list(new LambdaQueryWrapper<AgentAccessGrant>()
                .in(AgentAccessGrant::getAgentId, agentIds));
        Map<Long, List<AgentAccessGrant>> grantMap = grants.stream().collect(
                Collectors.groupingBy(AgentAccessGrant::getAgentId));

        List<AgentVersion> versions = agentIds.isEmpty() ? List.of()
                : versionMapper.selectList(new LambdaQueryWrapper<AgentVersion>()
                        .in(AgentVersion::getAgentId, agentIds)
                        .eq(AgentVersion::getStatus, AgentConstant.AGENT_VERSION_STATUS_PUBLISHED)
                        .orderByDesc(AgentVersion::getVersionNo));
        Map<Long, AgentVersion> versionMap = versions.stream().collect(
                Collectors.toMap(
                        AgentVersion::getAgentId,
                        Function.identity(),
                        (left, right) -> left));

        Set<Long> modelConfigIds = versions.stream()
                .map(AgentVersion::getModelConfigId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, AgentModelConfig> modelConfigMap = modelConfigIds.isEmpty() ? Map.of()
                : modelConfigMapper.selectBatchIds(modelConfigIds).stream().collect(
                        Collectors.toMap(AgentModelConfig::getId, Function.identity()));

        return new AvailableContext(
                grantMap,
                versionMap,
                modelConfigMap,
                currentUserId(),
                currentRoleIds(),
                currentDeptId());
    }

    /**
     * 计算当前用户是否能看到 Agent：公开直接命中，授权模式还需用户/角色/部门命中。
     */
    private boolean canAccess(AgentDefinition agent, AvailableContext context) {
        if (Integer.valueOf(2).equals(agent.getAccessMode())) {
            return true;
        }
        List<AgentAccessGrant> grants = context.grantMap().getOrDefault(agent.getId(), List.of());
        return grants.stream().anyMatch(grant -> matchesCurrentUser(grant, context));
    }

    /**
     * 判断指定授权对象是否命中当前用户的用户ID、角色集合或部门ID。
     */
    private static boolean matchesCurrentUser(
            AgentAccessGrant grant, AvailableContext context) {
        if (AgentConstant.AGENT_GRANT_SUBJECT_USER.equals(grant.getSubjectType())) {
            return context.userId().equals(grant.getSubjectId());
        }
        if (AgentConstant.AGENT_GRANT_SUBJECT_ROLE.equals(grant.getSubjectType())) {
            return context.roleIds().contains(grant.getSubjectId());
        }
        return AgentConstant.AGENT_GRANT_SUBJECT_DEPT.equals(grant.getSubjectType())
                && context.deptId() != null
                && context.deptId().equals(grant.getSubjectId());
    }

    private static AgentAvailableVO toAvailableVO(
            AgentDefinition agent, AvailableContext context) {
        AgentVersion version = context.versionMap().get(agent.getId());
        AgentAvailableVO vo = new AgentAvailableVO();
        vo.setId(agent.getId());
        vo.setAgentCode(agent.getAgentCode());
        vo.setAgentName(agent.getAgentName());
        vo.setDescription(agent.getDescription());
        vo.setIcon(agent.getIcon());
        if (version == null) {
            vo.setAvailable(false);
            vo.setUnavailableReason("Agent没有当前发布版本");
            return vo;
        }
        vo.setAgentVersionId(version.getId());
        vo.setVersionNo(version.getVersionNo());
        vo.setModelName(version.getModelName());

        AgentModelConfig modelConfig = context.modelConfigMap().get(version.getModelConfigId());
        if (modelConfig == null) {
            vo.setAvailable(false);
            vo.setUnavailableReason("模型接入配置不存在");
        } else if (!AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED.equals(modelConfig.getStatus())) {
            vo.setAvailable(false);
            vo.setUnavailableReason("模型接入配置已停用");
        } else if (modelConfig.getCredentialExpiresAt() != null
                && !modelConfig.getCredentialExpiresAt().isAfter(LocalDateTime.now())) {
            vo.setAvailable(false);
            vo.setUnavailableReason("模型凭证已过期");
        } else {
            vo.setAvailable(true);
        }
        return vo;
    }

    private Map<Long, String> loadSubjectNames(List<AgentAccessGrant> grants) {
        Map<Long, String> names = new HashMap<>();
        Set<Long> userIds = grants.stream()
                .filter(item -> AgentConstant.AGENT_GRANT_SUBJECT_USER.equals(item.getSubjectType()))
                .map(AgentAccessGrant::getSubjectId)
                .collect(Collectors.toSet());
        if (!userIds.isEmpty()) {
            ServerResponse<List<UserVO>> response = userClient.getUsersByTenantAndIds(
                    UserContext.getTenantId(),
                    userIds.stream().map(String::valueOf).toList());
            if (ServerResponse.isSuccess(response) && response.getData() != null) {
                response.getData().forEach(user -> names.put(
                        user.getUserId(),
                        StringUtils.defaultIfBlank(
                                user.getRealname(),
                                StringUtils.defaultIfBlank(user.getUsername(), "用户"))));
            }
        }
        Map<Long, String> roleNames = tenantRoles().stream()
                .filter(role -> role.getRoleId() != null && StringUtils.isNotBlank(role.getRoleName()))
                .collect(Collectors.toMap(
                        RoleVO::getRoleId, RoleVO::getRoleName, (left, right) -> left));
        Map<Long, String> deptNames = flattenDepts(tenantDepts()).stream()
                .filter(dept -> dept.getDeptId() != null && StringUtils.isNotBlank(dept.getDeptName()))
                .collect(Collectors.toMap(
                        DeptVO::getDeptId, DeptVO::getDeptName, (left, right) -> left));
        grants.forEach(grant -> {
            if (AgentConstant.AGENT_GRANT_SUBJECT_ROLE.equals(grant.getSubjectType())) {
                names.put(grant.getSubjectId(), roleNames.get(grant.getSubjectId()));
            } else if (AgentConstant.AGENT_GRANT_SUBJECT_DEPT.equals(grant.getSubjectType())) {
                names.put(grant.getSubjectId(), deptNames.get(grant.getSubjectId()));
            }
        });
        return names;
    }

    /**
     * 按授权对象类型校验用户、角色或部门在当前租户内真实存在。
     */
    private void validateSubjects(Integer subjectType, List<Long> subjectIds) {
        if (AgentConstant.AGENT_GRANT_SUBJECT_USER.equals(subjectType)) {
            ServerResponse<List<UserVO>> response = userClient.getUsersByTenantAndIds(
                    UserContext.getTenantId(),
                    subjectIds.stream().map(String::valueOf).toList());
            Set<Long> existing = ServerResponse.isSuccess(response) && response.getData() != null
                    ? response.getData().stream().map(UserVO::getUserId).collect(Collectors.toSet())
                    : Set.of();
            requireAllExist(subjectIds, existing, "用户");
            return;
        }
        if (AgentConstant.AGENT_GRANT_SUBJECT_ROLE.equals(subjectType)) {
            Set<Long> existing = tenantRoles().stream()
                    .map(RoleVO::getRoleId)
                    .collect(Collectors.toSet());
            requireAllExist(subjectIds, existing, "角色");
            return;
        }
        if (AgentConstant.AGENT_GRANT_SUBJECT_DEPT.equals(subjectType)) {
            Set<Long> existing = flattenDepts(tenantDepts()).stream()
                    .map(DeptVO::getDeptId)
                    .collect(Collectors.toSet());
            requireAllExist(subjectIds, existing, "部门");
            return;
        }
        throw new SysException("授权对象类型仅支持用户、角色、部门");
    }

    private static void requireAllExist(
            List<Long> subjectIds, Set<Long> existingIds, String subjectName) {
        if (!existingIds.containsAll(subjectIds)) {
            throw new SysException(subjectName + "不存在、已停用或不属于当前租户");
        }
    }

    private Set<Long> currentRoleIds() {
        ServerResponse<Set<Long>> response = userShiroClient.getRoleIds(
                UserContext.getUserId(), UserContext.getTenantId());
        return ServerResponse.isSuccess(response) && response.getData() != null
                ? response.getData()
                : Set.of();
    }

    private Long currentDeptId() {
        ServerResponse<UserDept> response = userClient.getUserDept(
                UserContext.getTenantId(), UserContext.getUserId());
        return ServerResponse.isSuccess(response)
                && response.getData() != null
                ? response.getData().getDeptId()
                : null;
    }

    private List<RoleVO> tenantRoles() {
        ServerResponse<List<RoleVO>> response =
                userShiroClient.getTenantRoles(UserContext.getTenantId());
        return ServerResponse.isSuccess(response) && response.getData() != null
                ? response.getData()
                : List.of();
    }

    private List<DeptVO> tenantDepts() {
        ServerResponse<List<DeptVO>> response =
                userShiroClient.getTenantDepts(UserContext.getTenantId());
        return ServerResponse.isSuccess(response) && response.getData() != null
                ? response.getData()
                : List.of();
    }

    private static List<DeptVO> flattenDepts(List<DeptVO> roots) {
        List<DeptVO> result = new ArrayList<>();
        for (DeptVO root : roots) {
            flattenDept(root, result);
        }
        return result;
    }

    private static void flattenDept(DeptVO dept, List<DeptVO> target) {
        if (dept == null) {
            return;
        }
        target.add(dept);
        for (DeptVO child : dept.getChildren() == null ? Collections.<DeptVO>emptyList() : dept.getChildren()) {
            flattenDept(child, target);
        }
    }

    private static List<Long> normalizeSubjectIds(List<Long> subjectIds) {
        if (subjectIds == null || subjectIds.isEmpty()) {
            throw new SysException("授权对象不能为空");
        }
        List<Long> result = new ArrayList<>(subjectIds.stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toCollection(LinkedHashSet::new)));
        if (result.isEmpty()) {
            throw new SysException("授权对象不能为空");
        }
        return result;
    }

    private static Long currentUserId() {
        try {
            return Long.valueOf(UserContext.getUserId());
        } catch (Exception e) {
            throw new SysException("无法获取当前用户");
        }
    }

    private record AvailableContext(
            Map<Long, List<AgentAccessGrant>> grantMap,
            Map<Long, AgentVersion> versionMap,
            Map<Long, AgentModelConfig> modelConfigMap,
            Long userId,
            Set<Long> roleIds,
            Long deptId) {
    }
}
