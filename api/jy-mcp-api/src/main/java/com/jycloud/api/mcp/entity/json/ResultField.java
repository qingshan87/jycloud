package com.jycloud.api.mcp.entity.json;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * 上游响应字段说明。
 */
@Data
@Schema(name = "ResultField", description = "上游响应字段说明")
public class ResultField {

    @Schema(description = "字段英文名称")
    private String fieldEn;

    @Schema(description = "字段名称")
    private String fieldName;

    @Schema(description = "字段类型 field/map/table")
    private String fieldType;

    @Schema(description = "字段值类型")
    private String valueType;

    @Schema(description = "字段说明")
    private String description;

    @Schema(description = "子字段")
    private List<ResultField> children;
}
