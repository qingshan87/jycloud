package com.jycloud.service.user.service.impl;

import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.user.constant.DataScopeEnum;
import com.jycloud.api.user.constant.DataScopeSubjectTypeEnum;
import com.jycloud.api.user.entity.DataScopeRule;
import com.jycloud.api.user.entity.UserDataPermission;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.service.user.repository.mapper.UserDataPermissionMapper;
import com.jycloud.service.user.service.DataScopeRuleService;
import com.jycloud.service.user.service.UserDataPermissionService;
import com.jycloud.service.user.service.UserDeptService;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户数据权限兼容入口实现。
 *
 * <p>所有读写均委托 DataScopeRuleService。用户主部门以 t_user_dept 为准，旧表仅保留用于
 * 一次性数据迁移，不再写入新的规则。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDataPermissionServiceImpl extends ServiceImpl<UserDataPermissionMapper, UserDataPermission> implements UserDataPermissionService {

    private final DataScopeRuleService dataScopeRuleService;
    private final UserDeptService userDeptService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setDataPermission(Long userId, String dataScope) {
        DataScopeEnum scope = DataScopeEnum.of(dataScope);
        if (userId == null || scope == null) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT);
        }
        String tenantId = UserContext.getTenantId();
        if (StringUtils.isBlank(tenantId)) {
            throw new SysException("租户ID不能为空");
        }

        // 用户直接规则会覆盖角色规则；这里禁止继续写入旧表，确保只有一份有效事实。
        dataScopeRuleService.setRule(DataScopeSubjectTypeEnum.USER, userId, scope.getCode(), 1);
        log.info("用户数据权限已设置: userId={}, dataScope={}, tenantId={}", userId, scope.getCode(), tenantId);
    }

    @Override
    public UserDataPermission getDataPermission(Long userId, String tenantId) {
        if (userId == null || StringUtils.isBlank(tenantId)) {
            return null;
        }
        DataScopeRule rule = dataScopeRuleService.getRule(tenantId, DataScopeSubjectTypeEnum.USER, userId);
        if (rule == null || !Integer.valueOf(1).equals(rule.getStatus())) {
            return null;
        }
        // 返回旧接口结构，但值完全来自新规则表和用户当前主部门。
        UserDataPermission permission = new UserDataPermission();
        permission.setUserId(userId);
        permission.setTenantId(tenantId);
        permission.setDataScope(rule.getScopeType());
        UserDept userDept = userDeptService.getUserDept(userId, tenantId);
        if (userDept != null) {
            permission.setDeptId(String.valueOf(userDept.getDeptId()));
        }
        return permission;
    }
}
