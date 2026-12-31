package com.jycloud.api.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.io.Serializable;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户数据权限历史表实体。
 *
 * <p>阶段 1 的规则已迁移到 t_data_scope_rule。该实体仅用于历史表清理和兼容接口返回，
 * 新业务不得直接读写旧表。</p>
 */
@Getter
@Setter
@TableName("t_user_data_permission")
@Schema(name = "UserDataPermission", description = "用户数据权限表")
public class UserDataPermission implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    @Schema(description = "用户id")
    @TableField("user_id")
    private Long userId;

    @Schema(description = "数据权限范围：SELF=本人，DEPT=本部门，DEPT_AND_CHILD=本部门及下级，ALL_TENANT=全租户")
    @TableField("data_scope")
    private String dataScope;

    @Schema(description = "部门ID")
    @TableField("dept_id")
    private String deptId;

    @Schema(description = "租户ID")
    @TableField("tenant_id")
    private String tenantId;
}
