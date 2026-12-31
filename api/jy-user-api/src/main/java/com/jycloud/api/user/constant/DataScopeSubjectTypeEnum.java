package com.jycloud.api.user.constant;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 通用数据范围规则的主体类型。
 *
 * <p>用户规则优先于角色规则；没有用户直接规则时才读取启用角色的规则。</p>
 */
@Getter
public enum DataScopeSubjectTypeEnum {

    USER("USER", "用户"),

    ROLE("ROLE", "角色");

    private final String code;
    private final String desc;

    DataScopeSubjectTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    private static final Map<String, DataScopeSubjectTypeEnum> CODE_TO_ENUM =
            Arrays.stream(values())
                    .collect(Collectors.toMap(DataScopeSubjectTypeEnum::getCode, Function.identity()));

    /**
     * 按编码查询规则主体类型。
     *
     * @param code 主体类型编码
     * @return 对应枚举，无匹配时返回 null
     */
    public static DataScopeSubjectTypeEnum of(String code) {
        return code == null ? null : CODE_TO_ENUM.get(code);
    }

    /**
     * 判断编码是否为有效主体类型。
     *
     * @param code 主体类型编码
     * @return 是否有效
     */
    public static boolean isValid(String code) {
        return of(code) != null;
    }
}
