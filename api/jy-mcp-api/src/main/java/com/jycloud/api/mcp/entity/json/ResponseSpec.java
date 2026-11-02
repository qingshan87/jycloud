package com.jycloud.api.mcp.entity.json;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 上游响应声明，对应 t_mcp_tool.response_spec。
 */
@Data
@Schema(name = "ResponseSpec", description = "上游响应声明：解析规则和返回字段说明")
public class ResponseSpec {

    @Schema(description = "成功判定字段名")
    private String successField;

    @Schema(description = "成功判定值")
    private Object successValue;

    @Schema(description = "成功时解包路径")
    private String unwrapPath;

    @Schema(description = "业务码字段名")
    private String codeField;

    @Schema(description = "消息字段名")
    private String messageField;

    @Deprecated
    @Schema(description = "已废弃：仅用于兼容存量配置")
    private String responseType;

    @Deprecated
    @Schema(description = "已废弃：仅用于兼容存量配置")
    private Boolean rawOnError;

    @Schema(description = "返回说明")
    private String notes;

    @Schema(description = "返回字段说明")
    private List<ResultField> fields;

    @Schema(description = "返回数据处理规则")
    private List<OutputRule> outputRules;

    @Schema(description = "返回字段裁剪白名单（兼容字段）")
    private List<String> keepFields;
}
