package com.jycloud.api.user.client.fallback;

import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.api.user.entity.DeptManager;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.api.user.vo.EffectiveDataScopeVO;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.api.ServerResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Set;

/**
 * 用户信息查询失败兜底。
 */
@Slf4j
@RequiredArgsConstructor
public class UserClientFallback implements IUserClient {

    private final IUserClient delegate;

    @Override
    public ServerResponse<UserVO> getUserById(String userId) {
        try {
            return delegate.getUserById(userId);
        } catch (Exception e) {
            log.error("根据用户 ID 查询用户失败, userId={}", userId, e);
            return ServerResponse.errorResponseCode(ResponseCode.SYSTEM_INTERNAL_ERROR);
        }
    }

    @Override
    public ServerResponse<List<UserVO>> getUsersByIds(List<String> userIds) {
        try {
            return delegate.getUsersByIds(userIds);
        } catch (Exception e) {
            log.error("批量查询用户失败, userIds={}", userIds, e);
            return ServerResponse.errorResponseCode(ResponseCode.SYSTEM_INTERNAL_ERROR);
        }
    }

    @Override
    public ServerResponse<List<UserVO>> getUsersByTenantAndIds(
            String tenantId, List<String> userIds) {
        try {
            return delegate.getUsersByTenantAndIds(tenantId, userIds);
        } catch (Exception e) {
            log.error("按租户批量查询用户失败, tenantId={}, userIds={}", tenantId, userIds, e);
            return ServerResponse.errorResponseCode(ResponseCode.SYSTEM_INTERNAL_ERROR);
        }
    }

    @Override
    public ServerResponse<UserDept> getUserDept(String tenantId, String userId) {
        try {
            return delegate.getUserDept(tenantId, userId);
        } catch (Exception e) {
            log.error("查询用户部门关系失败, tenantId={}, userId={}", tenantId, userId, e);
            return ServerResponse.errorResponseCode(ResponseCode.SYSTEM_INTERNAL_ERROR);
        }
    }

    @Override
    public ServerResponse<Set<Long>> getDeptSubtreeIds(String tenantId, Long deptId) {
        try {
            return delegate.getDeptSubtreeIds(tenantId, deptId);
        } catch (Exception e) {
            log.error("查询部门子树失败, tenantId={}, deptId={}", tenantId, deptId, e);
            return ServerResponse.successData(Set.of());
        }
    }

    @Override
    public ServerResponse<List<DeptManager>> getDeptManagers(String tenantId, Long deptId) {
        try {
            return delegate.getDeptManagers(tenantId, deptId);
        } catch (Exception e) {
            log.error("查询部门负责人失败, tenantId={}, deptId={}", tenantId, deptId, e);
            return ServerResponse.successData(List.of());
        }
    }

    @Override
    public ServerResponse<EffectiveDataScopeVO> getEffectiveDataScope(String tenantId, Long userId) {
        try {
            return delegate.getEffectiveDataScope(tenantId, userId);
        } catch (Exception e) {
            log.error("查询有效数据范围失败, tenantId={}, userId={}", tenantId, userId, e);
            EffectiveDataScopeVO empty = new EffectiveDataScopeVO();
            empty.setTenantId(tenantId);
            empty.setUserId(userId);
            return ServerResponse.successData(empty);
        }
    }
}
