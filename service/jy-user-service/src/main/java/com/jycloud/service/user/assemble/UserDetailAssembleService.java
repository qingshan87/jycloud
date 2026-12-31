package com.jycloud.service.user.assemble;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.jycloud.api.user.constant.DataScopeEnum;
import com.jycloud.api.user.constant.DataScopeSubjectTypeEnum;
import com.jycloud.api.user.entity.Dept;
import com.jycloud.api.user.entity.DataScopeRule;
import com.jycloud.api.user.entity.UserDataPermission;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.api.user.vo.EffectiveDataScopeVO;
import com.jycloud.service.user.service.DataScopeRuleService;
import com.jycloud.service.user.service.UserDeptService;
import com.jycloud.service.user.repository.mapper.DeptMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Collections;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.jycloud.api.user.constant.UcConstant.SUPER_ADMIN_ID;

/**
 * 用户详情聚合服务
 * <p>
 * 负责给 {@link UserVO} 批量填充角色、部门、数据权限等关联信息。
 * 角色走缓存优先的 {@link UserRoleAssembleService}（缓存+版本号惰性失效）；
 * 部门与数据权限批量 IN 查询一次取回后按 userId 映射，避免 N+1。
 * </p>
 *
 * @author jycloud
 * @since 2026-08
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class UserDetailAssembleService {

    private final UserRoleAssembleService userRoleAssembleService;
    private final UserDeptService userDeptService;
    private final DataScopeRuleService dataScopeRuleService;
    private final DeptMapper deptMapper;

    /**
     * 批量填充用户列表的角色、部门、数据权限关联信息
     *
     * @param vos      用户 VO 列表（分页 records）
     * @param tenantId 租户 ID
     * @return 填充完成后的用户 VO 列表
     */
    public List<UserVO> fillAssociations(List<UserVO> vos, String tenantId) {
        if (CollectionUtils.isEmpty(vos) || StringUtils.isBlank(tenantId)) {
            return vos;
        }
        List<Long> userIds = vos.stream()
                .map(UserVO::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (userIds.isEmpty()) {
            return vos;
        }

        Map<Long, UserDept> deptMap = this.listUserDeptMap(userIds, tenantId);
        Map<Long, String> deptNameMap = listDeptNameMap(deptMap.values(), tenantId);
        Map<Long, EffectiveDataScopeVO> effectiveScopeMap =
                dataScopeRuleService.resolveEffectiveBatch(tenantId, userIds);
        Map<Long, DataScopeRule> directRuleMap =
                dataScopeRuleService.getRules(tenantId, DataScopeSubjectTypeEnum.USER, userIds);

        for (UserVO vo : vos) {
            UserDept userDept = deptMap.get(vo.getUserId());
            vo.setUserDept(userDept);
            vo.setDeptId(userDept == null ? null : userDept.getDeptId());
            vo.setDeptName(userDept == null ? null : deptNameMap.get(userDept.getDeptId()));
            DataScopeRule directRule = directRuleMap.get(vo.getUserId());
            vo.setDataPermission(toLegacyPermission(directRule));
            EffectiveDataScopeVO effective = effectiveScopeMap.get(vo.getUserId());
            if (effective != null && effective.getScopeType() != null) {
                vo.setEffectiveDataScope(effective.getScopeType());
                if (SUPER_ADMIN_ID.equals(String.valueOf(vo.getUserId()))) {
                    vo.setEffectiveDataScopeSource("SUPER_ADMIN");
                } else {
                    vo.setEffectiveDataScopeSource(
                            directRule != null && Integer.valueOf(1).equals(directRule.getStatus())
                                    ? "DIRECT" : "ROLE");
                }
                DataScopeEnum scope = DataScopeEnum.of(effective.getScopeType());
                vo.setEffectiveDataScopeLabel(scope == null ? effective.getScopeType() : scope.getDesc());
            } else {
                vo.setEffectiveDataScopeSource("NONE");
                vo.setEffectiveDataScopeLabel("无有效规则");
            }
            vo.setRoles(userRoleAssembleService.listUserRoles(vo.getUserId(), tenantId));
        }
        return vos;
    }

    /**
     * 批量查询用户部门并按 userId 映射（同一用户仅保留一条）
     */
    private Map<Long, UserDept> listUserDeptMap(List<Long> userIds, String tenantId) {
        List<UserDept> list = userDeptService.list(new LambdaQueryWrapper<UserDept>()
                .in(UserDept::getUserId, userIds)
                .eq(UserDept::getTenantId, tenantId));
        if (CollectionUtils.isEmpty(list)) {
            return Collections.emptyMap();
        }
        return list.stream().collect(Collectors.toMap(UserDept::getUserId, Function.identity(), (a, b) -> a));
    }

    private Map<Long, String> listDeptNameMap(
            Collection<UserDept> userDepts, String tenantId) {
        Set<Long> deptIds = userDepts.stream()
                .map(UserDept::getDeptId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (deptIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return deptMapper.selectBatchIds(deptIds).stream()
                .filter(dept -> StringUtils.equals(tenantId, dept.getTenantId()))
                .collect(Collectors.toMap(Dept::getDeptId, Dept::getDeptName, (left, right) -> left));
    }

    private UserDataPermission toLegacyPermission(DataScopeRule rule) {
        if (rule == null || !Integer.valueOf(1).equals(rule.getStatus())) {
            return null;
        }
        UserDataPermission permission = new UserDataPermission();
        permission.setUserId(rule.getSubjectId());
        permission.setTenantId(rule.getTenantId());
        permission.setDataScope(rule.getScopeType());
        return permission;
    }
}
