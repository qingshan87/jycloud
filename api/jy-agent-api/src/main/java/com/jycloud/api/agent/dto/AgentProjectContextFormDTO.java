package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 项目上下文保存请求。
 */
@Data
@Schema(description = "项目上下文保存请求")
public class AgentProjectContextFormDTO {

    @NotNull(message = "上下文类型不能为空")
    @Min(value = 1, message = "上下文类型不正确")
    @Max(value = 5, message = "上下文类型不正确")
    @Schema(description = "类型 1=事实 2=偏好 3=任务摘要 4=产物 5=引用")
    private Integer contextType;

    @Size(max = 255, message = "上下文标题不能超过255个字符")
    @Schema(description = "上下文标题")
    private String title;

    @NotBlank(message = "上下文内容不能为空")
    @Schema(description = "上下文内容")
    private String content;

    @Schema(description = "过期时间，为空表示长期有效")
    private LocalDateTime expiresAt;
}
