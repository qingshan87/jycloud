package com.jycloud.api.user.client;

import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.api.user.vo.DeptVO;
import com.jycloud.api.user.vo.RoleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.List;
import java.util.Set;

/**
 * 用户角色与权限服务客户端。
 */
@Tag(name = "[Client内部接口]-用户权限服务客户端", description = "供业务系统查询用户角色与权限")
@HttpExchange(url = IUserShiroClient.API_PREFIX, accept = "application/json")
public interface IUserShiroClient {

    String API_PREFIX = ServiceConstant.CLIENT_PATH_PREFIX + "/user-authority";

    @Operation(summary = "获取用户角色标识集合")
    @GetExchange("/roles")
    ServerResponse<Set<String>> getRoles(@RequestParam("userId") String userId,
                                         @RequestParam("tenantId") String tenantId);

    @Operation(summary = "获取用户启用角色ID集合")
    @GetExchange("/role-ids")
    ServerResponse<Set<Long>> getRoleIds(@RequestParam("userId") String userId,
                                         @RequestParam("tenantId") String tenantId);

    @Operation(summary = "获取租户管理员角色ID集合")
    @GetExchange("/admin-role-ids")
    ServerResponse<Set<Long>> getAdminRoleIds(@RequestParam("tenantId") String tenantId);

    @Operation(summary = "获取租户启用角色ID集合")
    @GetExchange("/tenant-role-ids")
    ServerResponse<Set<Long>> getTenantRoleIds(@RequestParam("tenantId") String tenantId);

    @Operation(summary = "获取租户启用角色列表")
    @GetExchange("/tenant-roles")
    ServerResponse<List<RoleVO>> getTenantRoles(@RequestParam("tenantId") String tenantId);

    @Operation(summary = "获取租户部门树")
    @GetExchange("/tenant-depts")
    ServerResponse<List<DeptVO>> getTenantDepts(@RequestParam("tenantId") String tenantId);

    @Operation(summary = "获取用户权限标识集合")
    @GetExchange("/permissions")
    ServerResponse<Set<String>> getPermissions(@RequestParam("userId") String userId,
                                               @RequestParam("tenantId") String tenantId);
}
