package com.jycloud.api.mcp.entity.json;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.hibernate.validator.constraints.Range;

import java.util.List;

/**
 * MCP 工具入参字段树节点，对应 t_mcp_tool.param_fields。
 */
@Data
@Schema(name = "ParamField", description = "MCP 工具参数字段")
public class ParamField {

    @Schema(description = "字段英文名称")
    private String fieldEn;

    @Schema(description = "字段名称")
    private String fieldName;

    @Schema(description = "字段类型 field/map/table")
    private String fieldType;

    @Schema(description = "字段值类型 string/integer")
    private String valueType;

    @Schema(description = "字段默认值")
    private Object defaultValue;

    @Schema(description = "字段说明")
    private String description;

    @Range(min = 0, max = 1, message = "required 只支持 1（必填）或 0（非必填）")
    @Schema(description = "是否必填 1是 0否")
    private Byte required;

    @Schema(description = "参数位置 path/query/body/header")
    private String position;

    @Schema(description = "标量字段示例值")
    private String examples;

    @Schema(description = "子字段")
    private List<ParamField> children;
}
