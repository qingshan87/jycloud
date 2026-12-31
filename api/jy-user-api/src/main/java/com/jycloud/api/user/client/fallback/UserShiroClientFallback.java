package com.jycloud.api.user.client.fallback;

import com.jycloud.api.user.client.IUserShiroClient;
import com.jycloud.api.user.vo.DeptVO;
import com.jycloud.api.user.vo.RoleVO;
import com.jycloud.tool.common.api.ServerResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;
import java.util.Set;

/**
 * 用户角色与权限查询失败兜底。
 *
 * <p>失败时返回空集合，保持 fail-close：服务不可用时不得误放行。</p>
 */
@Slf4j
@RequiredArgsConstructor
public class UserShiroClientFallback implements IUserShiroClient {

    private final IUserShiroClient delegate;

    @Override
    public ServerResponse<Set<String>> getRoles(String userId, String tenantId) {
        try {
            return delegate.getRoles(userId, tenantId);
        } catch (Exception e) {
            log.error("查询用户角色失败, userId={}, tenantId={}", userId, tenantId, e);
            return ServerResponse.successData(Set.of());
        }
    }

    @Override
    public ServerResponse<Set<Long>> getRoleIds(String userId, String tenantId) {
        try {
            return delegate.getRoleIds(userId, tenantId);
        } catch (Exception e) {
            log.error("查询用户角色ID失败, userId={}, tenantId={}", userId, tenantId, e);
            return ServerResponse.successData(Set.of());
        }
    }

    @Override
    public ServerResponse<Set<Long>> getAdminRoleIds(String tenantId) {
        try {
            return delegate.getAdminRoleIds(tenantId);
        } catch (Exception e) {
            log.error("查询租户管理员角色失败, tenantId={}", tenantId, e);
            return ServerResponse.successData(Set.of());
        }
    }

    @Override
    public ServerResponse<Set<Long>> getTenantRoleIds(String tenantId) {
        try {
            return delegate.getTenantRoleIds(tenantId);
        } catch (Exception e) {
            log.error("查询租户角色失败, tenantId={}", tenantId, e);
            return ServerResponse.successData(Set.of());
        }
    }

    @Override
    public ServerResponse<List<RoleVO>> getTenantRoles(String tenantId) {
        try {
            return delegate.getTenantRoles(tenantId);
        } catch (Exception e) {
            log.error("查询租户角色列表失败, tenantId={}", tenantId, e);
            return ServerResponse.successData(List.of());
        }
    }

    @Override
    public ServerResponse<List<DeptVO>> getTenantDepts(String tenantId) {
        try {
            return delegate.getTenantDepts(tenantId);
        } catch (Exception e) {
            log.error("查询租户部门树失败, tenantId={}", tenantId, e);
            return ServerResponse.successData(List.of());
        }
    }

    @Override
    public ServerResponse<Set<String>> getPermissions(String userId, String tenantId) {
        try {
            return delegate.getPermissions(userId, tenantId);
        } catch (Exception e) {
            log.error("查询用户权限失败, userId={}, tenantId={}", userId, tenantId, e);
            return ServerResponse.successData(Set.of());
        }
    }
}
