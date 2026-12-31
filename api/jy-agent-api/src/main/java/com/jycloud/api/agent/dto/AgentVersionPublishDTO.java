package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Agent 版本发布请求。
 */
@Data
@Schema(description = "Agent版本发布请求")
public class AgentVersionPublishDTO {

    @NotNull(message = "Agent版本ID不能为空")
    @Schema(description = "要发布的草稿版本ID")
    private Long versionId;

    @Size(max = 2048, message = "发布说明不能超过2048个字符")
    @Schema(description = "发布说明")
    private String releaseNote;
}
