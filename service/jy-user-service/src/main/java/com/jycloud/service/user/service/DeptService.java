package com.jycloud.service.user.service;

import com.jycloud.api.user.entity.Dept;
import com.jycloud.api.user.vo.DeptVO;
import com.baomidou.mybatisplus.spring.service.IService;

import java.util.List;
import java.util.Collection;
import java.util.Map;
import java.util.Set;

/**
 * 部门树与部门主数据服务。
 *
 * <p>部门是用户中心组织范围的基础数据，所有外部系统统一引用 deptId。</p>
 */
public interface DeptService extends IService<Dept> {

    /**
     * 查询租户部门树
     *
     * @param tenantId 租户 ID
     * @return 部门树
     */
    List<DeptVO> listDeptTree(String tenantId);

    /**
     * 新增部门。
     *
     * <p>要求同级名称在租户内唯一，上级部门存在且处于启用状态；初始版本号为 0。</p>
     *
     * @param dept 部门实体
     * @return 保存后的部门
     */
    Dept createDept(Dept dept);

    /**
     * 使用乐观锁更新部门基本信息、上级关系和启停状态。
     *
     * <p>不允许移动到自身或下级部门；停用前要求没有启用中的下级部门且未绑定用户。
     * version 不一致时拒绝更新，调用方需刷新后重试。</p>
     *
     * @param dept 部门实体
     * @return 更新后的部门
     */
    Dept updateDept(Dept dept);

    /**
     * 删除尚未使用的部门。
     *
     * <p>存在下级部门、绑定用户或负责人关系时拒绝删除；有历史引用的部门只能停用。</p>
     *
     * @param deptId 部门 ID
     */
    void deleteDept(Long deptId);

    /**
     * 根据 ID 查询部门
     *
     * @param deptId 部门 ID
     * @return 部门
     */
    Dept getDeptById(Long deptId);

    /**
     * 返回指定部门及其全部下级部门 ID。部门不存在或不属于租户时返回空集合。
     *
     * @param deptId 起始部门 ID
     * @param tenantId 租户 ID
     * @return 部门及全部下级部门 ID
     */
    Set<Long> listDeptAndDescendantIds(Long deptId, String tenantId);

    /**
     * 批量计算多个起始部门的完整子树，供列表页一次加载完成范围数据。
     *
     * @param deptIds 起始部门 ID 集合
     * @param tenantId 租户 ID
     * @return 起始部门 ID 到部门及全部下级 ID 的映射
     */
    Map<Long, Set<Long>> listDeptAndDescendantIdsBatch(Collection<Long> deptIds, String tenantId);
}
