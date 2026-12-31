package com.jycloud.service.user.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.user.constant.DeptManagerTypeEnum;
import com.jycloud.api.user.entity.DeptManager;

import java.util.List;
import java.util.Collection;

/**
 * 部门负责人关系服务。
 *
 * <p>负责人用于审批责任解析和业务分派，不依赖部门成员关系。</p>
 */
public interface DeptManagerService extends IService<DeptManager> {

    /**
     * 设置部门主要负责人或代理负责人。
     *
     * <p>同一部门同一类型只保留一条当前记录；启用时校验负责人属于当前租户且用户有效。
     * 更新已有关系时通过 version 乐观锁防止并发覆盖。</p>
     *
     * @param deptId 部门 ID
     * @param userId 负责人用户 ID
     * @param managerType 负责人类型
     * @param status 状态：0=停用，1=启用；为空时按启用处理
     * @return 保存后的负责人关系
     */
    DeptManager setManager(Long deptId, Long userId, DeptManagerTypeEnum managerType, Integer status);

    /**
     * 查询部门当前启用中的负责人。
     *
     * @param deptId 部门 ID
     * @param tenantId 租户 ID
     * @return 主要负责人、代理负责人列表
     */
    List<DeptManager> listActiveManagers(Long deptId, String tenantId);

    /**
     * 批量查询多个部门的有效负责人，供部门树一次加载完成。
     *
     * @param deptIds 部门 ID 集合
     * @param tenantId 租户 ID
     * @return 全部有效负责人关系
     */
    List<DeptManager> listActiveManagersBatch(Collection<Long> deptIds, String tenantId);

    /**
     * 判断部门是否存在任何负责人关系记录。
     *
     * <p>停用记录也计入，用于阻止删除存在历史责任关系的部门。</p>
     *
     * @param deptId 部门 ID
     * @return 是否存在负责人关系记录
     */
    boolean existsManagerRelationByDeptId(Long deptId);
}
