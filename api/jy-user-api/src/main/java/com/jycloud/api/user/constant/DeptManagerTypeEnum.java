package com.jycloud.api.user.constant;

import lombok.Getter;

import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 部门负责人类型。
 */
@Getter
public enum DeptManagerTypeEnum {

    /** 主要负责人，用于部门负责人审批和责任解析。 */
    PRIMARY("PRIMARY", "主要负责人"),

    /** 代理负责人，在主负责人不能处理时承担代理责任。 */
    ACTING("ACTING", "代理负责人");

    private final String code;
    private final String desc;

    DeptManagerTypeEnum(String code, String desc) {
        this.code = code;
        this.desc = desc;
    }

    private static final Map<String, DeptManagerTypeEnum> CODE_TO_ENUM =
            Arrays.stream(values())
                    .collect(Collectors.toMap(DeptManagerTypeEnum::getCode, Function.identity()));

    /**
     * 按编码查询负责人类型。
     *
     * @param code 负责人类型编码
     * @return 对应枚举，无匹配时返回 null
     */
    public static DeptManagerTypeEnum of(String code) {
        return code == null ? null : CODE_TO_ENUM.get(code);
    }
}
