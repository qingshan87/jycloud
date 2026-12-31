package com.jycloud.service.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.user.constant.DeptManagerTypeEnum;
import com.jycloud.api.user.entity.Dept;
import com.jycloud.api.user.entity.DeptManager;
import com.jycloud.api.user.entity.User;
import com.jycloud.api.user.entity.UserTenant;
import com.jycloud.service.user.repository.mapper.DeptManagerMapper;
import com.jycloud.service.user.repository.mapper.DeptMapper;
import com.jycloud.service.user.repository.mapper.UserMapper;
import com.jycloud.service.user.service.DeptManagerService;
import com.jycloud.service.user.service.UserTenantService;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Collection;

/**
 * 部门负责人关系服务实现。
 *
 * <p>负责人关系独立于用户主部门。同一部门同一类型只保存一条记录，调整时使用版本号条件更新。</p>
 */
@Service
@RequiredArgsConstructor
public class DeptManagerServiceImpl extends ServiceImpl<DeptManagerMapper, DeptManager>
        implements DeptManagerService {

    private final DeptMapper deptMapper;
    private final UserMapper userMapper;
    private final UserTenantService userTenantService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DeptManager setManager(Long deptId, Long userId, DeptManagerTypeEnum managerType,
                                  Integer status) {
        String tenantId = UserContext.getTenantId();
        if (StringUtils.isBlank(tenantId) || deptId == null || userId == null
                || managerType == null
                || (status != null && status != 0 && status != 1)) {
            throw new SysException(ResponseCode.PARAMETER_IS_INCORRECT);
        }
        int targetStatus = status == null ? 1 : status;
        // 负责人只能配置到当前租户的启用部门，避免为历史停用部门产生新的有效责任关系。
        Dept dept = deptMapper.selectById(deptId);
        if (dept == null || !StringUtils.equals(tenantId, dept.getTenantId())) {
            throw new SysException("部门不存在或不属于当前租户");
        }
        if (!Integer.valueOf(1).equals(dept.getStatus())) {
            throw new SysException("部门已停用，不能设置负责人");
        }
        if (targetStatus == 1) {
            // 负责人不必是部门成员，但必须是当前租户下的有效用户。
            User user = userMapper.selectById(userId);
            boolean tenantMember = userTenantService.exists(new LambdaQueryWrapper<UserTenant>()
                    .eq(UserTenant::getTenantId, tenantId)
                    .eq(UserTenant::getUserId, userId)
                    .eq(UserTenant::getStatus, 1));
            if (user == null || !Integer.valueOf(1).equals(user.getStatus()) || !tenantMember) {
                throw new SysException("负责人必须是当前租户的有效用户");
            }
        }

        DeptManager existing = this.getOne(new LambdaQueryWrapper<DeptManager>()
                .eq(DeptManager::getTenantId, tenantId)
                .eq(DeptManager::getDeptId, deptId)
                .eq(DeptManager::getManagerType, managerType.getCode()));
        if (existing == null) {
            DeptManager manager = new DeptManager();
            manager.setDeptId(deptId);
            manager.setUserId(userId);
            manager.setManagerType(managerType.getCode());
            manager.setStatus(targetStatus);
            manager.setVersion(0);
            manager.setTenantId(tenantId);
            this.save(manager);
            return manager;
        }
        int affected = this.baseMapper.update(null, new LambdaUpdateWrapper<DeptManager>()
                .eq(DeptManager::getId, existing.getId())
                .eq(DeptManager::getTenantId, tenantId)
                .eq(DeptManager::getVersion, existing.getVersion())
                .set(DeptManager::getUserId, userId)
                .set(DeptManager::getStatus, targetStatus)
                .setSql("version = version + 1"));
        if (affected == 0) {
            throw new SysException("部门负责人已被其他请求修改，请刷新后重试");
        }
        return this.getById(existing.getId());
    }

    @Override
    public List<DeptManager> listActiveManagers(Long deptId, String tenantId) {
        return listActiveManagersBatch(deptId == null ? List.of() : List.of(deptId), tenantId);
    }

    @Override
    public List<DeptManager> listActiveManagersBatch(Collection<Long> deptIds, String tenantId) {
        if (deptIds == null || deptIds.isEmpty() || StringUtils.isBlank(tenantId)) {
            return List.of();
        }
        return this.list(new LambdaQueryWrapper<DeptManager>()
                .eq(DeptManager::getTenantId, tenantId)
                .in(DeptManager::getDeptId, deptIds)
                .eq(DeptManager::getStatus, 1)
                .orderByAsc(DeptManager::getDeptId)
                .orderByAsc(DeptManager::getManagerType));
    }

    @Override
    public boolean existsManagerRelationByDeptId(Long deptId) {
        return deptId != null && this.count(new LambdaQueryWrapper<DeptManager>()
                .eq(DeptManager::getDeptId, deptId)) > 0;
    }
}
