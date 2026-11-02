package com.jycloud.api.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 表格展示字段映射配置。
 */
@Data
@Schema(description = "表格字段映射配置")
public class TableFieldMapDto {

    @Schema(description = "映射类型，对应 TableColumnEnum.code")
    private String column;

    @Schema(description = "源字段到展示字段的映射")
    private Map<String, String> fieldMap = new HashMap<>();

    private List<String> fieldIds = new ArrayList<>();

    private Map<String, Object> dataMap = new HashMap<>();
}
