package com.jycloud.service.user.service;

import com.jycloud.api.user.entity.UserDataPermission;
import com.baomidou.mybatisplus.spring.service.IService;

/**
 * 用户数据权限兼容入口。
 *
 * <p>接口参数和返回值只使用新数据范围枚举，实际规则保存在 t_data_scope_rule；
 * t_user_data_permission 仅供历史数据迁移和清理使用。</p>
 */
public interface UserDataPermissionService extends IService<UserDataPermission> {

    /**
     * 设置当前租户下用户的直接数据范围规则。
     *
     * <p>用户直接规则会覆盖全部角色规则，且只接受新数据范围枚举编码。</p>
     *
     * @param userId 用户 ID
     * @param dataScope 数据权限范围：SELF/DEPT/DEPT_AND_CHILD/ALL_TENANT
     */
    void setDataPermission(Long userId, String dataScope);

    /**
     * 查询用户在指定租户下启用中的直接数据范围规则。
     *
     * @param userId   用户 ID
     * @param tenantId 租户 ID
     * @return 用户数据权限视图，无启用规则时返回 null
     */
    UserDataPermission getDataPermission(Long userId, String tenantId);
}
