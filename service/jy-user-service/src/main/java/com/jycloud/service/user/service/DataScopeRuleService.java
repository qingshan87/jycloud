package com.jycloud.service.user.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.user.constant.DataScopeSubjectTypeEnum;
import com.jycloud.api.user.entity.DataScopeRule;
import com.jycloud.api.user.vo.EffectiveDataScopeVO;

import java.util.Collection;
import java.util.Map;

/**
 * 用户或角色通用数据范围规则服务。
 *
 * <p>规则只决定组织数据范围宽窄。用户直接规则优先；多角色规则取最高级别；无规则默认拒绝。</p>
 */
public interface DataScopeRuleService extends IService<DataScopeRule> {

    /**
     * 新增或更新用户/角色数据范围规则。
     *
     * <p>同一租户同一主体只保留一条规则，更新时使用 version 乐观锁。用户直接规则优先级高于
     * 全部角色规则。</p>
     *
     * @param subjectType 规则主体类型
     * @param subjectId 用户ID或角色ID
     * @param scopeType 数据范围编码
     * @param status 状态：0=停用，1=启用
     * @return 保存后的规则
     */
    DataScopeRule setRule(DataScopeSubjectTypeEnum subjectType, Long subjectId, String scopeType, Integer status);

    /**
     * 查询指定主体在租户内的数据范围规则。
     *
     * @param tenantId 租户 ID
     * @param subjectType 规则主体类型
     * @param subjectId 用户ID或角色ID
     * @return 规则，不存在时返回 null
     */
    DataScopeRule getRule(String tenantId, DataScopeSubjectTypeEnum subjectType, Long subjectId);

    /**
     * 批量查询主体数据范围规则，供角色列表等分页场景一次取回。
     *
     * @param tenantId 租户 ID
     * @param subjectType 规则主体类型
     * @param subjectIds 用户ID或角色ID集合
     * @return 主体 ID 到规则的映射
     */
    Map<Long, DataScopeRule> getRules(
            String tenantId, DataScopeSubjectTypeEnum subjectType, Collection<Long> subjectIds);

    /**
     * 解析用户最终生效的唯一数据范围。
     *
     * <p>用户直接规则优先；多角色规则按 SELF、DEPT、DEPT_AND_CHILD、ALL_TENANT 顺序取最高级别。
     * 用户非当前租户有效成员或没有有效规则时返回空范围，调用方必须默认拒绝。</p>
     *
     * @param tenantId 租户 ID
     * @param userId 用户 ID
     * @return 最终唯一有效数据范围及部门子树
     */
    EffectiveDataScopeVO resolveEffective(String tenantId, Long userId);

    /**
     * 批量解析多个用户的最终唯一数据范围，避免用户列表产生逐行查询。
     *
     * @param tenantId 租户 ID
     * @param userIds 用户 ID 集合
     * @return 用户 ID 到最终有效范围的映射；无有效范围的用户返回空范围
     */
    Map<Long, EffectiveDataScopeVO> resolveEffectiveBatch(String tenantId, Collection<Long> userIds);
}
