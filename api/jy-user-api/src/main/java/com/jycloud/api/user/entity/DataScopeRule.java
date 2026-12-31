package com.jycloud.api.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.jycloud.tool.common.base.TenantEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户或角色级通用数据范围规则。
 *
 * <p>同一租户同一主体只保留一条规则。规则只描述组织范围，ERP 仓库、客户、供应商等
 * 业务资源授权仍由业务系统独立校验。</p>
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("t_data_scope_rule")
public class DataScopeRule extends TenantEntity {

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @TableField("subject_type")
    @Schema(description = "主体类型：USER=用户，ROLE=角色")
    private String subjectType;

    @TableField("subject_id")
    @Schema(description = "用户ID或角色ID")
    private Long subjectId;

    @TableField("scope_type")
    @Schema(description = "数据范围：SELF=本人，DEPT=本部门，DEPT_AND_CHILD=本部门及下级，ALL_TENANT=全租户")
    private String scopeType;

    @TableField("status")
    @Schema(description = "状态：0=停用，1=启用")
    private Integer status;

    @TableField("version")
    @Schema(description = "乐观锁版本号")
    private Integer version;
}
