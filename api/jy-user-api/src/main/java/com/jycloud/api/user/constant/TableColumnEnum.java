package com.jycloud.api.user.constant;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 表格字段翻译类型。
 */
@Getter
@RequiredArgsConstructor
public enum TableColumnEnum {

    USER("user", "用户字段映射"),
    TENANT("tenant", "租户字段映射"),
    DEPT("dept", "部门字段映射"),
    CLIENT("client", "应用字段映射"),
    PROJECT("project", "项目字段映射");

    private final String code;
    private final String name;
}
