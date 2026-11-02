package com.jycloud.api.mcp.entity.json;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 上游返回数据处理规则。
 */
@Data
@Schema(name = "OutputRule", description = "上游返回数据处理规则")
public class OutputRule {

    @Schema(description = "字段路径")
    private String path;

    @Schema(description = "动作 keep/exclude/mask")
    private String action;

    @Schema(description = "掩码类型")
    private String maskType;
}
