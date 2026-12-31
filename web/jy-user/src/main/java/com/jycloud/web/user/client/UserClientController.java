package com.jycloud.web.user.client;

import com.jycloud.api.user.client.IMenuClient;
import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.client.IUserShiroClient;
import com.jycloud.api.user.constant.AdminRoleNameEnum;
import com.jycloud.api.user.entity.Menu;
import com.jycloud.api.user.entity.Role;
import com.jycloud.api.user.entity.User;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.api.user.entity.DeptManager;
import com.jycloud.api.user.entity.UserTenant;
import com.jycloud.api.user.vo.MenuVO;
import com.jycloud.api.user.vo.DeptVO;
import com.jycloud.api.user.vo.RoleVO;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.api.user.vo.EffectiveDataScopeVO;
import com.jycloud.service.user.service.DeptService;
import com.jycloud.service.user.service.DeptManagerService;
import com.jycloud.service.user.service.DataScopeRuleService;
import com.jycloud.service.user.service.RoleService;
import com.jycloud.service.user.service.UserDeptService;
import com.jycloud.service.user.service.UserService;
import com.jycloud.service.user.service.UserTenantService;
import com.jycloud.service.user.assemble.UserMenuAssembleService;
import com.jycloud.service.user.assemble.UserPermissionAssembleService;
import com.jycloud.service.user.assemble.UserRoleAssembleService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.util.CommonUtil;
import com.jycloud.tool.common.util.DtoEntityUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 用户权限 HTTP 服务接口实现
 * <p>
 * 向业务系统提供用户角色 / 权限标识 / 菜单数据，
 * 全部走用户中心本地缓存优先的聚合服务（{@link UserRoleAssembleService} 等），
 * 与鉴权切面（UserRoleProvider / UserPermissionProvider）数据口径一致。
 * </p>
 *
 * @author jycloud
 * @since 2026-08
 */
@Slf4j
@RestController
@RequiredArgsConstructor
public class UserClientController
        implements IUserClient, IUserShiroClient, IMenuClient {

    private static final int MAX_BATCH_SIZE = 200;

    private final UserRoleAssembleService userRoleAssembleService;
    private final UserPermissionAssembleService userPermissionAssembleService;
    private final UserMenuAssembleService userMenuAssembleService;
    private final RoleService roleService;
    private final DeptService deptService;
    private final DeptManagerService deptManagerService;
    private final DataScopeRuleService dataScopeRuleService;
    private final UserService userService;
    private final UserDeptService userDeptService;
    private final UserTenantService userTenantService;

    @Override
    public ServerResponse<UserVO> getUserById(String userId) {
        Long uid = CommonUtil.stringToLong(userId);
        if (uid == null) {
            return ServerResponse.errorMsg("非法 userId");
        }
        User user = userService.getUserById(uid);
        if (user == null) {
            return ServerResponse.errorResponseCode(ResponseCode.USER_NOT_EXIST);
        }
        return ServerResponse.successData(DtoEntityUtil.trans(user, UserVO.class));
    }

    @Override
    public ServerResponse<List<UserVO>> getUsersByIds(List<String> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return ServerResponse.successData(List.of());
        }
        List<Long> ids = userIds.stream()
                .map(CommonUtil::stringToLong)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (ids.size() > MAX_BATCH_SIZE) {
            return ServerResponse.errorMsg("单次最多查询 " + MAX_BATCH_SIZE + " 个用户");
        }
        if (ids.isEmpty()) {
            return ServerResponse.successData(List.of());
        }

        List<UserVO> users = userService.listByIds(ids).stream()
                .map(user -> DtoEntityUtil.trans(user, UserVO.class))
                .toList();
        return ServerResponse.successData(users);
    }

    @Override
    public ServerResponse<List<UserVO>> getUsersByTenantAndIds(
            String tenantId, List<String> userIds) {
        if (StringUtils.isBlank(tenantId)) {
            return ServerResponse.errorMsg("tenantId 不能为空");
        }
        if (userIds == null || userIds.isEmpty()) {
            return ServerResponse.successData(List.of());
        }
        List<Long> ids = userIds.stream()
                .map(CommonUtil::stringToLong)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        if (ids.isEmpty()) {
            return ServerResponse.successData(List.of());
        }
        Set<Long> memberIds = userTenantService.list(new LambdaQueryWrapper<UserTenant>()
                        .eq(UserTenant::getTenantId, tenantId)
                        .in(UserTenant::getUserId, ids)
                        .eq(UserTenant::getStatus, 1))
                .stream()
                .map(UserTenant::getUserId)
                .collect(Collectors.toSet());
        if (memberIds.isEmpty()) {
            return ServerResponse.successData(List.of());
        }
        return ServerResponse.successData(userService.listByIds(memberIds).stream()
                .map(user -> DtoEntityUtil.trans(user, UserVO.class))
                .toList());
    }

    @Override
    public ServerResponse<UserDept> getUserDept(String tenantId, String userId) {
        Long uid = CommonUtil.stringToLong(userId);
        if (StringUtils.isBlank(tenantId) || uid == null) {
            return ServerResponse.errorMsg("非法 userId 或 tenantId");
        }
        boolean tenantMember = userTenantService.exists(new LambdaQueryWrapper<UserTenant>()
                .eq(UserTenant::getTenantId, tenantId)
                .eq(UserTenant::getUserId, uid)
                .eq(UserTenant::getStatus, 1));
        if (!tenantMember) {
            return ServerResponse.successData(null);
        }
        return ServerResponse.successData(userDeptService.getUserDept(uid, tenantId));
    }

    @Override
    public ServerResponse<Set<Long>> getDeptSubtreeIds(String tenantId, Long deptId) {
        if (StringUtils.isBlank(tenantId) || deptId == null) {
            return ServerResponse.errorMsg("tenantId 或 deptId 不能为空");
        }
        return ServerResponse.successData(deptService.listDeptAndDescendantIds(deptId, tenantId));
    }

    @Override
    public ServerResponse<List<DeptManager>> getDeptManagers(String tenantId, Long deptId) {
        if (StringUtils.isBlank(tenantId) || deptId == null) {
            return ServerResponse.errorMsg("tenantId 或 deptId 不能为空");
        }
        return ServerResponse.successData(deptManagerService.listActiveManagers(deptId, tenantId));
    }

    @Override
    public ServerResponse<EffectiveDataScopeVO> getEffectiveDataScope(String tenantId, Long userId) {
        if (StringUtils.isBlank(tenantId) || userId == null) {
            return ServerResponse.errorMsg("tenantId 或 userId 不能为空");
        }
        return ServerResponse.successData(dataScopeRuleService.resolveEffective(tenantId, userId));
    }

    @Override
    public ServerResponse<Set<String>> getRoles(String userId, String tenantId) {
        Long uid = CommonUtil.stringToLong(userId);
        if (uid == null) {
            return ServerResponse.errorMsg("非法 userId");
        }
        Set<String> roles = userRoleAssembleService.listUserRoles(uid, tenantId).stream()
                .map(Role::getRoleName)
                .filter(StringUtils::isNotBlank)
                .collect(Collectors.toSet());
        return ServerResponse.successData(roles);
    }

    @Override
    public ServerResponse<Set<Long>> getRoleIds(String userId, String tenantId) {
        Long uid = CommonUtil.stringToLong(userId);
        if (uid == null || StringUtils.isBlank(tenantId)) {
            return ServerResponse.errorMsg("非法 userId 或 tenantId");
        }
        Set<Long> roleIds = userRoleAssembleService.listUserRoles(uid, tenantId).stream()
                .map(Role::getRoleId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        return ServerResponse.successData(roleIds);
    }

    @Override
    public ServerResponse<Set<Long>> getAdminRoleIds(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            return ServerResponse.errorMsg("tenantId 不能为空");
        }
        Set<Long> roleIds = roleService.list(new LambdaQueryWrapper<Role>()
                        .eq(Role::getTenantId, tenantId)
                        .eq(Role::getReadonly, 1)
                        .eq(Role::getStatus, 1)
                        .in(Role::getRoleName,
                                AdminRoleNameEnum.TENANT_ADMIN.getCode(),
                                AdminRoleNameEnum.SUPER_ADMIN.getCode()))
                .stream()
                .map(Role::getRoleId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        return ServerResponse.successData(roleIds);
    }

    @Override
    public ServerResponse<Set<Long>> getTenantRoleIds(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            return ServerResponse.errorMsg("tenantId 不能为空");
        }
        Set<Long> roleIds = roleService.list(new LambdaQueryWrapper<Role>()
                        .eq(Role::getTenantId, tenantId)
                        .eq(Role::getStatus, 1))
                .stream()
                .map(Role::getRoleId)
                .filter(java.util.Objects::nonNull)
                .collect(Collectors.toSet());
        return ServerResponse.successData(roleIds);
    }

    @Override
    public ServerResponse<List<RoleVO>> getTenantRoles(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            return ServerResponse.errorMsg("tenantId 不能为空");
        }
        return ServerResponse.successData(roleService.listByTenantId(tenantId, null));
    }

    @Override
    public ServerResponse<List<DeptVO>> getTenantDepts(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            return ServerResponse.errorMsg("tenantId 不能为空");
        }
        return ServerResponse.successData(deptService.listDeptTree(tenantId));
    }

    @Override
    public ServerResponse<Set<String>> getPermissions(String userId, String tenantId) {
        Long uid = CommonUtil.stringToLong(userId);
        if (uid == null) {
            return ServerResponse.errorMsg("非法 userId");
        }
        return ServerResponse.successData(userPermissionAssembleService.listPermissions(uid, tenantId));
    }

    @Override
    public ServerResponse<List<MenuVO>> getUserMenus(String userId, String tenantId) {
        Long uid = CommonUtil.stringToLong(userId);
        if (uid == null) {
            return ServerResponse.errorMsg("非法 userId");
        }
        List<Menu> menus = userMenuAssembleService.listUserMenus(uid, tenantId);
        List<MenuVO> vos = menus.stream()
                .map(menu -> DtoEntityUtil.trans(menu, MenuVO.class))
                .collect(Collectors.toList());
        return ServerResponse.successData(vos);
    }

    @Override
    public ServerResponse<List<MenuVO>> getUserMenuTree(String userId, String tenantId, String clientId) {
        Long uid = CommonUtil.stringToLong(userId);
        if (uid == null) {
            return ServerResponse.errorMsg("非法 userId");
        }
        return ServerResponse.successData(userMenuAssembleService.listUserMenuTree(uid, tenantId, clientId));
    }

    @Override
    public ServerResponse<List<Long>> getUserMenuIds(String userId, String tenantId) {
        Long uid = CommonUtil.stringToLong(userId);
        if (uid == null) {
            return ServerResponse.errorMsg("非法 userId");
        }
        return ServerResponse.successData(userMenuAssembleService.listUserMenuIds(uid, tenantId));
    }

}
