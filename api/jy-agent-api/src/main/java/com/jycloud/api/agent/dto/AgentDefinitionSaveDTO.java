package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.hibernate.validator.constraints.Range;

/**
 * Agent 定义保存请求。
 */
@Data
@Schema(description = "Agent定义保存请求")
public class AgentDefinitionSaveDTO {

    @NotBlank(message = "Agent编码不能为空")
    @Size(max = 64, message = "Agent编码不能超过64个字符")
    @Pattern(regexp = "^[a-z][a-z0-9_-]*$",
            message = "Agent编码只允许小写字母、数字、下划线和连字符")
    @Schema(description = "租户内稳定编码")
    private String agentCode;

    @NotBlank(message = "Agent名称不能为空")
    @Size(max = 128, message = "Agent名称不能超过128个字符")
    @Schema(description = "Agent名称")
    private String agentName;

    @Size(max = 1024, message = "Agent简介不能超过1024个字符")
    @Schema(description = "Agent简介")
    private String description;

    @Size(max = 512, message = "Agent图标不能超过512个字符")
    @Schema(description = "图标地址或标识")
    private String icon;

    @NotNull(message = "使用范围不能为空")
    @Range(min = 1, max = 2, message = "使用范围仅支持 1=指定授权、2=租户公开")
    @Schema(description = "使用范围 1=指定授权 2=租户公开")
    private Integer accessMode;

    @Min(value = 0, message = "排序不能小于0")
    @Schema(description = "排序")
    private Integer sort;
}
