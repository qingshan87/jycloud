package com.jycloud.service.user.service;

import com.jycloud.api.user.entity.UserDept;
import com.baomidou.mybatisplus.spring.service.IService;

/**
 * 用户当前主部门关系服务。
 *
 * <p>阶段 1 一个用户在一个租户内只有一个主部门，t_user_dept 是该关系的唯一事实来源。</p>
 */
public interface UserDeptService extends IService<UserDept> {

    /**
     * 设置用户当前租户的主部门。
     *
     * <p>已有关系时原地更新，不重复插入；部门必须属于当前租户且处于启用状态。
     * 用户必须是当前租户有效成员。</p>
     *
     * @param userId 用户 ID
     * @param deptId 部门 ID，为空表示解除主部门绑定
     */
    void setUserDept(Long userId, Long deptId);

    /**
     * 查询用户在指定租户下的部门关联
     *
     * @param userId   用户 ID
     * @param tenantId 租户 ID
     * @return 用户部门关联，无则返回 null
     */
    UserDept getUserDept(Long userId, String tenantId);

    /**
     * 判断部门是否仍绑定任何用户主部门关系。
     *
     * @param deptId 部门 ID
     * @return 是否已绑定用户
     */
    boolean existsByDeptId(Long deptId);
}
