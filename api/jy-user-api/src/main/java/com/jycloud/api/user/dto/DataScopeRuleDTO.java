package com.jycloud.api.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 设置用户或角色数据范围的请求。
 */
@Data
@Schema(description = "设置数据范围规则")
public class DataScopeRuleDTO {

    @NotBlank
    @Schema(description = "USER=用户，ROLE=角色")
    private String subjectType;

    @NotNull
    @Min(1)
    @Schema(description = "用户ID或角色ID")
    private Long subjectId;

    @NotBlank
    @Schema(description = "SELF/DEPT/DEPT_AND_CHILD/ALL_TENANT")
    private String scopeType;

    @NotNull
    @Schema(description = "状态：0=停用，1=启用")
    private Integer status;
}
