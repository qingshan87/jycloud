package com.jycloud.service.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.user.constant.AuthorityCategoryEnum;
import com.jycloud.api.user.constant.DataScopeEnum;
import com.jycloud.api.user.constant.DataScopeSubjectTypeEnum;
import com.jycloud.api.user.entity.DataScopeRule;
import com.jycloud.api.user.entity.Dept;
import com.jycloud.api.user.entity.Role;
import com.jycloud.api.user.entity.User;
import com.jycloud.api.user.entity.UserAuthority;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.api.user.entity.UserTenant;
import com.jycloud.api.user.vo.EffectiveDataScopeVO;
import com.jycloud.service.user.cache.DataScopeVersionCache;
import com.jycloud.service.user.cache.UserDataScopeCache;
import com.jycloud.service.user.repository.mapper.DataScopeRuleMapper;
import com.jycloud.service.user.repository.mapper.RoleMapper;
import com.jycloud.service.user.repository.mapper.UserMapper;
import com.jycloud.service.user.service.DataScopeRuleService;
import com.jycloud.service.user.service.DeptService;
import com.jycloud.service.user.service.UserAuthorityService;
import com.jycloud.service.user.service.UserDeptService;
import com.jycloud.service.user.service.UserTenantService;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.jycloud.api.user.constant.UcConstant.SUPER_ADMIN_ID;

/**
 * 用户或角色通用数据范围规则服务实现。
 *
 * <p>规则更新使用版本号乐观锁；有效范围按用户直接规则优先、角色规则取最高级别解析。
 * 该服务不处理 ERP 仓库、客户、供应商等业务资源授权。</p>
 */
@Service
@RequiredArgsConstructor
public class DataScopeRuleServiceImpl extends ServiceImpl<DataScopeRuleMapper, DataScopeRule>
        implements DataScopeRuleService {

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final UserTenantService userTenantService;
    private final UserDeptService userDeptService;
    private final DeptService deptService;
    private final UserAuthorityService userAuthorityService;
    private final DataScopeVersionCache dataScopeVersionCache;
    private final UserDataScopeCache userDataScopeCache;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DataScopeRule setRule(DataScopeSubjectTypeEnum subjectType, Long subjectId,
                                 String scopeType, Integer status) {
        String tenantId = UserContext.getTenantId();
        String normalizedScopeType = normalizeScope(scopeType);
        if (StringUtils.isBlank(tenantId) || subjectId == null || status == null
                || (status != 0 && status != 1)
                || subjectType == null
                || normalizedScopeType == null) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT);
        }
        validateSubject(tenantId, subjectType, subjectId, status);

        DataScopeRule existing = getRule(tenantId, subjectType, subjectId);
        if (existing == null) {
            DataScopeRule rule = new DataScopeRule();
            rule.setSubjectType(subjectType.getCode());
            rule.setSubjectId(subjectId);
            rule.setScopeType(normalizedScopeType);
            rule.setStatus(status);
            rule.setVersion(0);
            rule.setTenantId(tenantId);
            this.save(rule);
            dataScopeVersionCache.incr(tenantId);
            return rule;
        }
        int affected = this.baseMapper.update(null, new LambdaUpdateWrapper<DataScopeRule>()
                .eq(DataScopeRule::getId, existing.getId())
                .eq(DataScopeRule::getTenantId, tenantId)
                .eq(DataScopeRule::getVersion, existing.getVersion())
                .set(DataScopeRule::getScopeType, normalizedScopeType)
                .set(DataScopeRule::getStatus, status)
                .setSql("version = version + 1"));
        if (affected == 0) {
            throw new SysException("数据范围规则已被其他请求修改，请刷新后重试");
        }
        dataScopeVersionCache.incr(tenantId);
        return this.getById(existing.getId());
    }

    @Override
    public DataScopeRule getRule(String tenantId, DataScopeSubjectTypeEnum subjectType, Long subjectId) {
        if (StringUtils.isBlank(tenantId) || subjectType == null || subjectId == null) {
            return null;
        }
        return this.getOne(new LambdaQueryWrapper<DataScopeRule>()
                .eq(DataScopeRule::getTenantId, tenantId)
                .eq(DataScopeRule::getSubjectType, subjectType.getCode())
                .eq(DataScopeRule::getSubjectId, subjectId));
    }

    @Override
    public Map<Long, DataScopeRule> getRules(
            String tenantId, DataScopeSubjectTypeEnum subjectType, Collection<Long> subjectIds) {
        if (StringUtils.isBlank(tenantId) || subjectType == null
                || subjectIds == null || subjectIds.isEmpty()) {
            return Map.of();
        }
        List<Long> ids = subjectIds.stream().filter(Objects::nonNull).distinct().toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return this.list(new LambdaQueryWrapper<DataScopeRule>()
                        .eq(DataScopeRule::getTenantId, tenantId)
                        .eq(DataScopeRule::getSubjectType, subjectType.getCode())
                        .in(DataScopeRule::getSubjectId, ids))
                .stream()
                .collect(Collectors.toMap(
                        DataScopeRule::getSubjectId,
                        Function.identity(),
                        (left, right) -> left));
    }

    @Override
    public EffectiveDataScopeVO resolveEffective(String tenantId, Long userId) {
        EffectiveDataScopeVO result = new EffectiveDataScopeVO();
        result.setTenantId(tenantId);
        result.setUserId(userId);
        if (StringUtils.isBlank(tenantId) || userId == null) {
            return result;
        }
        long version = dataScopeVersionCache.getVersion(tenantId);
        EffectiveDataScopeVO cached = userDataScopeCache.getScope(userId, tenantId, version);
        if (cached != null) {
            return cached;
        }
        EffectiveDataScopeVO resolved = resolveEffectiveFromDb(tenantId, userId);
        if (version == dataScopeVersionCache.getVersion(tenantId)) {
            resolved.setScopeVersion(version);
            userDataScopeCache.cacheScope(resolved, userId, tenantId, version);
        }
        resolved.setScopeVersion(version);
        return resolved;
    }

    private EffectiveDataScopeVO resolveEffectiveFromDb(String tenantId, Long userId) {
        EffectiveDataScopeVO result = new EffectiveDataScopeVO();
        result.setTenantId(tenantId);
        result.setUserId(userId);
        if (StringUtils.isBlank(tenantId) || userId == null || !isActiveTenantMember(tenantId, userId)) {
            return result;
        }

        UserDept userDept = userDeptService.getUserDept(userId, tenantId);
        Long deptId = userDept == null ? null : userDept.getDeptId();
        result.setDeptId(deptId);
        if (deptId != null) {
            Dept dept = deptService.getById(deptId);
            result.setDeptName(dept == null ? null : dept.getDeptName());
        }
        if (SUPER_ADMIN_ID.equals(String.valueOf(userId))) {
            result.setScopeType(DataScopeEnum.ALL_TENANT.getCode());
            result.setAllTenant(true);
            return result;
        }

        DataScopeRule direct = getRule(tenantId, DataScopeSubjectTypeEnum.USER, userId);
        List<DataScopeRule> rules = new ArrayList<>();
        if (direct != null && Integer.valueOf(1).equals(direct.getStatus())) {
            rules.add(direct);
        } else {
            rules.addAll(listActiveRoleRules(tenantId, userId));
        }
        if (rules.isEmpty()) {
            return result;
        }

        DataScopeEnum selected = rules.stream()
                .map(rule -> DataScopeEnum.of(rule.getScopeType()))
                .filter(Objects::nonNull)
                .max(Comparator.comparingInt(DataScopeEnum::ordinal))
                .orElseThrow(() -> new SysException("数据范围规则配置无效"));
        result.setScopeType(selected.getCode());
        if (selected == DataScopeEnum.ALL_TENANT) {
            result.setAllTenant(true);
        } else if (selected == DataScopeEnum.DEPT && deptId != null) {
            result.setDeptIds(Set.of(deptId));
        } else if (selected == DataScopeEnum.DEPT_AND_CHILD && deptId != null) {
            result.setDeptIds(deptService.listDeptAndDescendantIds(deptId, tenantId));
        }
        return result;
    }

    @Override
    public Map<Long, EffectiveDataScopeVO> resolveEffectiveBatch(
            String tenantId, Collection<Long> userIds) {
        List<Long> ids = userIds == null ? List.of()
                : userIds.stream().filter(Objects::nonNull).distinct().toList();
        Map<Long, EffectiveDataScopeVO> resultMap = new LinkedHashMap<>();
        ids.forEach(userId -> {
            EffectiveDataScopeVO result = new EffectiveDataScopeVO();
            result.setTenantId(tenantId);
            result.setUserId(userId);
            resultMap.put(userId, result);
        });
        if (StringUtils.isBlank(tenantId) || ids.isEmpty()) {
            return resultMap;
        }
        long version = dataScopeVersionCache.getVersion(tenantId);
        List<Long> missingIds = new ArrayList<>();
        for (Long userId : ids) {
            EffectiveDataScopeVO cached = userDataScopeCache.getScope(userId, tenantId, version);
            if (cached != null) {
                resultMap.put(userId, cached);
            } else {
                missingIds.add(userId);
            }
        }
        if (missingIds.isEmpty()) {
            return resultMap;
        }
        Map<Long, EffectiveDataScopeVO> resolved =
                resolveEffectiveBatchFromDb(tenantId, missingIds);
        resultMap.putAll(resolved);
        if (version == dataScopeVersionCache.getVersion(tenantId)) {
            resolved.forEach((userId, scope) -> {
                scope.setScopeVersion(version);
                userDataScopeCache.cacheScope(scope, userId, tenantId, version);
            });
        }
        resolved.forEach((userId, scope) -> scope.setScopeVersion(version));
        return resultMap;
    }

    private Map<Long, EffectiveDataScopeVO> resolveEffectiveBatchFromDb(
            String tenantId, Collection<Long> userIds) {
        List<Long> ids = userIds == null ? List.of()
                : userIds.stream().filter(Objects::nonNull).distinct().toList();
        Map<Long, EffectiveDataScopeVO> resultMap = new LinkedHashMap<>();
        ids.forEach(userId -> {
            EffectiveDataScopeVO result = new EffectiveDataScopeVO();
            result.setTenantId(tenantId);
            result.setUserId(userId);
            resultMap.put(userId, result);
        });
        if (StringUtils.isBlank(tenantId) || ids.isEmpty()) {
            return resultMap;
        }

        Set<Long> activeUserIds = userMapper.selectBatchIds(ids).stream()
                .filter(user -> Integer.valueOf(1).equals(user.getStatus()))
                .map(User::getUserId)
                .collect(Collectors.toSet());
        if (activeUserIds.isEmpty()) {
            return resultMap;
        }
        Set<Long> tenantUserIds = userTenantService.list(new LambdaQueryWrapper<UserTenant>()
                        .eq(UserTenant::getTenantId, tenantId)
                        .in(UserTenant::getUserId, activeUserIds)
                        .eq(UserTenant::getStatus, 1))
                .stream()
                .map(UserTenant::getUserId)
                .collect(Collectors.toSet());
        activeUserIds.retainAll(tenantUserIds);
        if (activeUserIds.isEmpty()) {
            return resultMap;
        }

        Map<Long, Long> userDeptMap = userDeptService.list(new LambdaQueryWrapper<UserDept>()
                        .eq(UserDept::getTenantId, tenantId)
                        .in(UserDept::getUserId, activeUserIds))
                .stream()
                .filter(dept -> dept.getUserId() != null && dept.getDeptId() != null)
                .collect(Collectors.toMap(UserDept::getUserId, UserDept::getDeptId, (left, right) -> left));
        Set<Long> deptIds = new HashSet<>(userDeptMap.values());
        Map<Long, String> deptNameMap = deptIds.isEmpty() ? Map.of()
                : deptService.listByIds(deptIds).stream()
                .filter(dept -> StringUtils.equals(tenantId, dept.getTenantId()))
                .collect(Collectors.toMap(Dept::getDeptId, Dept::getDeptName, (left, right) -> left));
        for (Long userId : activeUserIds) {
            Long deptId = userDeptMap.get(userId);
            EffectiveDataScopeVO result = resultMap.get(userId);
            result.setDeptId(deptId);
            result.setDeptName(deptId == null ? null : deptNameMap.get(deptId));
            if (SUPER_ADMIN_ID.equals(String.valueOf(userId))) {
                result.setScopeType(DataScopeEnum.ALL_TENANT.getCode());
                result.setAllTenant(true);
            }
        }

        Map<Long, DataScopeRule> directRuleMap =
                getRules(tenantId, DataScopeSubjectTypeEnum.USER, activeUserIds);

        List<UserAuthority> roleAuthorities = userAuthorityService.list(
                new LambdaQueryWrapper<UserAuthority>()
                        .eq(UserAuthority::getTenantId, tenantId)
                        .eq(UserAuthority::getCategory, AuthorityCategoryEnum.ROLE.getCode())
                        .in(UserAuthority::getUserId, activeUserIds));
        Set<Long> allRoleIds = roleAuthorities.stream()
                .map(UserAuthority::getDataId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> activeRoleIds = allRoleIds.isEmpty() ? Set.of()
                : roleMapper.selectBatchIds(allRoleIds).stream()
                .filter(role -> StringUtils.equals(tenantId, role.getTenantId()))
                .filter(role -> Integer.valueOf(1).equals(role.getStatus()))
                .map(Role::getRoleId)
                .collect(Collectors.toSet());
        Map<Long, DataScopeRule> roleRuleMap = getRules(
                tenantId, DataScopeSubjectTypeEnum.ROLE, activeRoleIds);
        Map<Long, Set<Long>> userRoleMap = new HashMap<>();
        roleAuthorities.stream()
                .filter(authority -> activeRoleIds.contains(authority.getDataId()))
                .forEach(authority -> userRoleMap
                        .computeIfAbsent(authority.getUserId(), key -> new HashSet<>())
                        .add(authority.getDataId()));

        Map<Long, List<DataScopeRule>> selectedRulesMap = new HashMap<>();
        Set<Long> needSubtreeDeptIds = new HashSet<>();
        Map<Long, DataScopeEnum> selectedScopeMap = new HashMap<>();
        for (Long userId : activeUserIds) {
            if (SUPER_ADMIN_ID.equals(String.valueOf(userId))) {
                continue;
            }
            DataScopeRule direct = directRuleMap.get(userId);
            List<DataScopeRule> rules = new ArrayList<>();
            if (direct != null && Integer.valueOf(1).equals(direct.getStatus())) {
                rules.add(direct);
            } else {
                for (Long roleId : userRoleMap.getOrDefault(userId, Set.of())) {
                    DataScopeRule roleRule = roleRuleMap.get(roleId);
                    if (roleRule != null && Integer.valueOf(1).equals(roleRule.getStatus())) {
                        rules.add(roleRule);
                    }
                }
            }
            if (rules.isEmpty()) {
                continue;
            }
            DataScopeEnum selectedScope = rules.stream()
                    .map(rule -> DataScopeEnum.of(rule.getScopeType()))
                    .filter(Objects::nonNull)
                    .max(Comparator.comparingInt(DataScopeEnum::ordinal))
                    .orElse(null);
            if (selectedScope == null) {
                continue;
            }
            selectedRulesMap.put(userId, rules);
            selectedScopeMap.put(userId, selectedScope);
            Long deptId = userDeptMap.get(userId);
            if (selectedScope == DataScopeEnum.DEPT_AND_CHILD && deptId != null) {
                needSubtreeDeptIds.add(deptId);
            }
        }
        Map<Long, Set<Long>> deptSubtreeMap =
                deptService.listDeptAndDescendantIdsBatch(needSubtreeDeptIds, tenantId);

        for (Map.Entry<Long, List<DataScopeRule>> entry : selectedRulesMap.entrySet()) {
            Long userId = entry.getKey();
            List<DataScopeRule> rules = entry.getValue();
            DataScopeEnum selectedScope = selectedScopeMap.get(userId);
            Long deptId = userDeptMap.get(userId);
            EffectiveDataScopeVO result = resultMap.get(userId);
            result.setScopeType(selectedScope.getCode());
            if (selectedScope == DataScopeEnum.ALL_TENANT) {
                result.setAllTenant(true);
            } else if (selectedScope == DataScopeEnum.DEPT && deptId != null) {
                result.setDeptIds(Set.of(deptId));
            } else if (selectedScope == DataScopeEnum.DEPT_AND_CHILD && deptId != null) {
                result.setDeptIds(deptSubtreeMap.getOrDefault(deptId, Set.of()));
            }
        }
        return resultMap;
    }

    /**
     * 查询用户全部启用角色下的有效数据范围规则。
     */
    private List<DataScopeRule> listActiveRoleRules(String tenantId, Long userId) {
        Set<Long> roleIds = userAuthorityService.listDataIds(
                userId, tenantId, AuthorityCategoryEnum.ROLE.getCode());
        if (roleIds.isEmpty()) {
            return List.of();
        }
        Set<Long> activeRoleIds = roleMapper.selectBatchIds(roleIds).stream()
                .filter(role -> StringUtils.equals(tenantId, role.getTenantId()))
                .filter(role -> Integer.valueOf(1).equals(role.getStatus()))
                .map(Role::getRoleId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (activeRoleIds.isEmpty()) {
            return List.of();
        }

        return this.list(new LambdaQueryWrapper<DataScopeRule>()
                .eq(DataScopeRule::getTenantId, tenantId)
                .eq(DataScopeRule::getSubjectType, DataScopeSubjectTypeEnum.ROLE.getCode())
                .in(DataScopeRule::getSubjectId, activeRoleIds)
                .eq(DataScopeRule::getStatus, 1));
    }

    /**
     * 校验规则主体存在、属于当前租户，并在启用规则时处于有效状态。
     */
    private void validateSubject(String tenantId, DataScopeSubjectTypeEnum subjectType,
                                 Long subjectId, Integer status) {
        if (subjectType == DataScopeSubjectTypeEnum.USER) {
            if (status == 1 && !isActiveTenantMember(tenantId, subjectId)) {
                throw new SysException("用户不存在、不属于当前租户或已停用");
            }
            return;
        }
        Role role = roleMapper.selectById(subjectId);
        if (role == null || !StringUtils.equals(tenantId, role.getTenantId())) {
            throw new SysException("角色不存在或不属于当前租户");
        }
        if (status == 1 && !Integer.valueOf(1).equals(role.getStatus())) {
            throw new SysException("角色已停用，不能启用数据范围规则");
        }
    }

    /**
     * 判断用户是否属于当前租户且处于有效状态。
     */
    private boolean isActiveTenantMember(String tenantId, Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            return false;
        }
        return userTenantService.exists(new LambdaQueryWrapper<UserTenant>()
                .eq(UserTenant::getTenantId, tenantId)
                .eq(UserTenant::getUserId, userId)
                .eq(UserTenant::getStatus, 1));
    }

    /**
     * 将外部范围编码严格转换为新数据范围枚举。
     */
    private String normalizeScope(String scopeType) {
        DataScopeEnum scope = DataScopeEnum.of(scopeType);
        if (scope == null) {
            return null;
        }
        return scope.getCode();
    }
}
