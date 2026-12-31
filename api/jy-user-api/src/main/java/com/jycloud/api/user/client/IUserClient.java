package com.jycloud.api.user.client;

import com.jycloud.api.user.entity.UserDept;
import com.jycloud.api.user.entity.DeptManager;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.api.user.vo.EffectiveDataScopeVO;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.List;
import java.util.Set;

/**
 * 用户信息服务客户端。
 */
@Tag(name = "[Client内部接口]-用户信息服务客户端", description = "供业务系统按用户 ID 直接查询用户信息")
@HttpExchange(url = IUserClient.API_PREFIX, accept = "application/json")
public interface IUserClient {

    String API_PREFIX = ServiceConstant.CLIENT_PATH_PREFIX + "/user-authority";

    @Operation(summary = "根据用户ID查询用户")
    @GetExchange("/by/userId")
    ServerResponse<UserVO> getUserById(@RequestParam("userId") String userId);

    @Operation(summary = "根据用户ID集合批量查询用户")
    @GetExchange("/by/userIds")
    ServerResponse<List<UserVO>> getUsersByIds(@RequestParam("userIds") List<String> userIds);

    @Operation(summary = "按租户和用户ID集合查询用户")
    @GetExchange("/by/tenant-userIds")
    ServerResponse<List<UserVO>> getUsersByTenantAndIds(
            @RequestParam("tenantId") String tenantId,
            @RequestParam("userIds") List<String> userIds);

    @Operation(summary = "按租户查询用户部门关系")
    @GetExchange("/user-dept")
    ServerResponse<UserDept> getUserDept(
            @RequestParam("tenantId") String tenantId,
            @RequestParam("userId") String userId);

    @Operation(summary = "查询部门及全部下级部门ID")
    @GetExchange("/dept-subtree")
    ServerResponse<Set<Long>> getDeptSubtreeIds(
            @RequestParam("tenantId") String tenantId,
            @RequestParam("deptId") Long deptId);

    @Operation(summary = "查询部门有效负责人")
    @GetExchange("/dept-managers")
    ServerResponse<List<DeptManager>> getDeptManagers(
            @RequestParam("tenantId") String tenantId,
            @RequestParam("deptId") Long deptId);

    @Operation(summary = "查询用户在当前租户的有效通用数据范围")
    @GetExchange("/effective-data-scope")
    ServerResponse<EffectiveDataScopeVO> getEffectiveDataScope(
            @RequestParam("tenantId") String tenantId,
            @RequestParam("userId") Long userId);
}
