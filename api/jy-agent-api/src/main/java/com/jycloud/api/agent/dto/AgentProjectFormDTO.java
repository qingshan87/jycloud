package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 项目保存请求。
 */
@Data
@Schema(description = "项目保存请求")
public class AgentProjectFormDTO {

    @NotBlank(message = "项目名称不能为空")
    @Size(max = 128, message = "项目名称不能超过128个字符")
    @Schema(description = "项目名称")
    private String projectName;

    @Size(max = 1024, message = "项目说明不能超过1024个字符")
    @Schema(description = "项目说明")
    private String description;
}
