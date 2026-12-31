package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.List;

/**
 * Agent 版本工具绑定保存请求。
 */
@Data
@Schema(description = "Agent版本工具绑定保存请求")
public class AgentVersionToolSaveDTO {

    @NotNull(message = "Agent版本ID不能为空")
    @Schema(description = "Agent草稿版本ID")
    private Long versionId;

    @Valid
    @NotNull(message = "工具列表不能为空")
    @Schema(description = "完整工具绑定列表；空数组表示清空")
    private List<AgentVersionToolItemDTO> tools;
}
