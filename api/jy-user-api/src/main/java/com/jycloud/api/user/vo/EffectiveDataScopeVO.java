package com.jycloud.api.user.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Set;

/**
 * 用户在当前租户下的有效通用数据范围。
 *
 * <p>存在启用中的用户直接规则时优先使用用户规则；否则合并全部启用角色规则并取最高级别。
 * 无有效规则时 scopeType 为空，调用方必须默认拒绝。</p>
 */
@Data
@Schema(description = "用户当前租户的有效通用数据范围")
public class EffectiveDataScopeVO {

    @Schema(description = "租户ID")
    private String tenantId;

    @Schema(description = "用户ID")
    private Long userId;

    @Schema(description = "用户当前主部门ID")
    private Long deptId;

    @Schema(description = "用户当前主部门名称")
    private String deptName;

    @Schema(description = "是否拥有当前租户全部数据范围")
    private boolean allTenant;

    @Schema(description = "最终唯一有效数据范围：SELF/DEPT/DEPT_AND_CHILD/ALL_TENANT；无规则时为空")
    private String scopeType;

    @Schema(description = "有效部门范围ID集合，包含本部门或本部门及下级")
    private Set<Long> deptIds = Set.of();

    @Schema(description = "租户数据范围版本号；部门、用户角色、用户主部门或规则变化时递增，用于缓存失效判断")
    private Long scopeVersion;
}
