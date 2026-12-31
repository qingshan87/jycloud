package com.jycloud.api.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 设置部门负责人请求。
 */
@Data
@Schema(description = "设置部门负责人请求")
public class DeptManagerDTO {

    @NotNull
    @Min(1)
    @Schema(description = "部门ID")
    private Long deptId;

    @NotNull
    @Min(1)
    @Schema(description = "负责人用户ID")
    private Long userId;

    @NotBlank
    @Schema(description = "PRIMARY=主要负责人，ACTING=代理负责人")
    private String managerType;

    @NotNull
    @Schema(description = "状态：0=停用，1=启用")
    private Integer status;
}
