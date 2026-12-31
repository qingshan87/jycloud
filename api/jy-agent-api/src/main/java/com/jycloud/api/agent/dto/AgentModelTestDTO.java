package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 模型连接测试请求。
 */
@Data
@Schema(description = "模型连接测试请求")
public class AgentModelTestDTO {

    @NotBlank(message = "测试模型不能为空")
    @Size(max = 128, message = "测试模型不能超过128个字符")
    @Schema(description = "要测试的模型名称")
    private String modelName;
}
