package com.jycloud.service.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.user.entity.Dept;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.api.user.entity.UserTenant;
import com.jycloud.service.user.repository.mapper.DeptMapper;
import com.jycloud.service.user.repository.mapper.UserMapper;
import com.jycloud.service.user.repository.mapper.UserDeptMapper;
import com.jycloud.service.user.cache.DataScopeVersionCache;
import com.jycloud.service.user.service.UserDeptService;
import com.jycloud.service.user.service.UserTenantService;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 用户当前主部门关系服务实现。
 *
 * <p>调整主部门时校验租户成员和部门状态，原地更新唯一关系，并同步兼容字段 t_user.dept_id。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDeptServiceImpl extends ServiceImpl<UserDeptMapper, UserDept> implements UserDeptService {

    private final DeptMapper deptMapper;
    private final UserMapper userMapper;
    private final UserTenantService userTenantService;
    private final DataScopeVersionCache dataScopeVersionCache;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void setUserDept(Long userId, Long deptId) {
        if (userId == null) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT);
        }
        String tenantId = UserContext.getTenantId();
        if (StringUtils.isBlank(tenantId)) {
            throw new SysException("租户ID不能为空");
        }

        // 先校验用户仍是当前租户有效成员，避免为已移出租户的用户建立组织关系。
        boolean tenantMember = userTenantService.exists(new LambdaQueryWrapper<UserTenant>()
                .eq(UserTenant::getTenantId, tenantId)
                .eq(UserTenant::getUserId, userId)
                .eq(UserTenant::getStatus, 1));
        if (!tenantMember) {
            throw new SysException("用户不属于当前租户或已停用");
        }

        UserDept existing = getUserDept(userId, tenantId);
        if (deptId == null) {
            if (existing != null) {
                this.removeById(existing.getId());
            }
            updateUserDepartmentCache(userId, null);
            dataScopeVersionCache.incr(tenantId);
            log.info("用户部门已解绑: userId={}, tenantId={}", userId, tenantId);
            return;
        }

        // 新主部门必须属于当前租户并处于启用状态。
        Dept dept = deptMapper.selectById(deptId);
        if (dept == null || !StringUtils.equals(tenantId, dept.getTenantId())) {
            throw new SysException("部门不存在或不属于当前租户");
        }
        if (!Integer.valueOf(1).equals(dept.getStatus())) {
            throw new SysException("部门已停用，不能设置为用户主部门");
        }

        // 同一用户在一个租户内只有一条主部门记录，存在时原地更新。
        if (existing == null) {
            UserDept userDept = new UserDept();
            userDept.setUserId(userId);
            userDept.setDeptId(deptId);
            userDept.setTenantId(tenantId);
            this.save(userDept);
        } else {
            existing.setDeptId(deptId);
            this.updateById(existing);
        }
        updateUserDepartmentCache(userId, deptId);
        dataScopeVersionCache.incr(tenantId);
        log.info("用户部门已设置: userId={}, deptId={}, tenantId={}", userId, deptId, tenantId);
    }

    @Override
    public UserDept getUserDept(Long userId, String tenantId) {
        if (userId == null || StringUtils.isBlank(tenantId)) {
            return null;
        }
        return this.getOne(new LambdaQueryWrapper<UserDept>()
                .eq(UserDept::getUserId, userId)
                .eq(UserDept::getTenantId, tenantId));
    }

    @Override
    public boolean existsByDeptId(Long deptId) {
        if (deptId == null) {
            return false;
        }
        return this.count(new LambdaQueryWrapper<UserDept>().eq(UserDept::getDeptId, deptId)) > 0;
    }

    /**
     * 同步旧接口兼容字段 t_user.dept_id，唯一事实来源仍为 t_user_dept。
     */
    private void updateUserDepartmentCache(Long userId, Long deptId) {
        userMapper.updateDeptCache(userId, deptId);
    }
}
