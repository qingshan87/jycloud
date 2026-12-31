package com.jycloud.api.user.constant;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 用户或角色的通用数据范围级别。
 *
 * <p>枚举声明顺序代表范围由窄到宽：SELF &lt; DEPT &lt; DEPT_AND_CHILD &lt; ALL_TENANT。
 * 解析多角色规则时按枚举顺序取最高级别。</p>
 */
@Getter
public enum DataScopeEnum {

    /** 本人 */
    SELF("SELF", "本人"),

    /** 本部门 */
    DEPT("DEPT", "本部门"),

    /** 本部门及全部下级部门 */
    DEPT_AND_CHILD("DEPT_AND_CHILD", "本部门及下级"),

    /** 当前租户全部数据 */
    ALL_TENANT("ALL_TENANT", "全租户");

    private final String code;
    private final String desc;

    DataScopeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    private static final Map<String, DataScopeEnum> CODE_TO_ENUM =
            Arrays.stream(values())
                    .collect(Collectors.toMap(DataScopeEnum::getCode, Function.identity()));

    /**
     * 按编码查询数据范围。
     *
     * @param code 数据范围编码
     * @return 对应枚举，无匹配时返回 null
     */
    public static DataScopeEnum of(String code) {
        return code == null ? null : CODE_TO_ENUM.get(code);
    }

    /**
     * 判断编码是否为有效数据范围。
     *
     * @param code 数据范围编码
     * @return 是否有效
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
