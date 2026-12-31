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
 * 部门负责人关系。
 *
 * <p>负责人是部门责任属性，不要求同时对应用户的主部门为该部门。同一部门同一负责人类型
 * 只保留一条当前记录，通过 version 乐观锁处理并发调整。</p>
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName("t_dept_manager")
@Schema(name = "DeptManager", description = "部门负责人关系")
public class DeptManager extends TenantEntity {

    @TableId(value = "id", type = IdType.AUTO)
    @Schema(description = "主键ID")
    private Long id;

    @TableField("dept_id")
    @Schema(description = "部门ID")
    private Long deptId;

    @TableField("user_id")
    @Schema(description = "负责人用户ID")
    private Long userId;

    @TableField("manager_type")
    @Schema(description = "负责人类型：PRIMARY=主要负责人，ACTING=代理负责人")
    private String managerType;

    @TableField("status")
    @Schema(description = "状态：0=停用，1=启用")
    private Integer status;

    @TableField("version")
    @Schema(description = "乐观锁版本号")
    private Integer version;
}
