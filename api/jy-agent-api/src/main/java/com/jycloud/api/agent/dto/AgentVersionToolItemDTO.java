package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.hibernate.validator.constraints.Range;

/**
 * Agent 版本工具绑定项。
 */
@Data
@Schema(description = "Agent版本工具绑定项")
public class AgentVersionToolItemDTO {

    @NotNull(message = "工具来源不能为空")
    @Range(min = 1, max = 1, message = "当前仅支持 1=MCP 工具")
    @Schema(description = "工具来源 1=MCP 2=内置")
    private Integer toolSource;

    @NotNull(message = "工具ID不能为空")
    @Schema(description = "MCP工具目录ID")
    private Long toolId;

    @NotBlank(message = "工具编码不能为空")
    @Size(max = 64, message = "工具编码不能超过64个字符")
    @Schema(description = "工具编码")
    private String toolCode;

    @NotNull(message = "执行方式不能为空")
    @Range(min = 1, max = 2, message = "执行方式仅支持 1=自动执行 2=执行前确认")
    @Schema(description = "执行方式 1=自动执行 2=执行前确认")
    private Integer executionMode;
}
