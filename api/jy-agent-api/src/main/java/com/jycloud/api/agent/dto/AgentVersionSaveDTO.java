package com.jycloud.api.agent.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * Agent 草稿版本保存请求。
 *
 * <p>已有草稿时覆盖更新；没有草稿时创建新版本并分配版本号。
 */
@Data
@Schema(description = "Agent草稿版本保存请求")
public class AgentVersionSaveDTO {

    @NotNull(message = "Agent ID不能为空")
    @Schema(description = "Agent定义ID")
    private Long agentId;

    @NotBlank(message = "Agent名称不能为空")
    @Size(max = 128, message = "Agent名称不能超过128个字符")
    @Schema(description = "Agent名称快照")
    private String agentName;

    @Size(max = 1024, message = "Agent简介不能超过1024个字符")
    @Schema(description = "Agent简介快照")
    private String description;

    @Size(max = 512, message = "Agent图标不能超过512个字符")
    @Schema(description = "Agent图标快照")
    private String icon;

    @NotNull(message = "模型配置不能为空")
    @Schema(description = "模型接入配置ID")
    private Long modelConfigId;

    @NotBlank(message = "模型名称不能为空")
    @Size(max = 128, message = "模型名称不能超过128个字符")
    @Schema(description = "具体模型名称")
    private String modelName;

    @Valid
    @NotNull(message = "模型参数不能为空")
    @Schema(description = "模型生成参数")
    private AgentModelParamsDTO modelParams;

    @NotBlank(message = "系统提示词不能为空")
    @Size(max = 50000, message = "系统提示词不能超过50000个字符")
    @Schema(description = "系统提示词")
    private String systemPrompt;

    @Size(max = 2048, message = "欢迎语不能超过2048个字符")
    @Schema(description = "欢迎语")
    private String welcomeMessage;

    @Size(max = 10, message = "推荐问题不能超过10个")
    @Schema(description = "推荐问题")
    private List<@Size(max = 500, message = "推荐问题不能超过500个字符") String> suggestedPrompts;

    @Valid
    @NotNull(message = "运行参数不能为空")
    @Schema(description = "运行时资源限制")
    private AgentRuntimeConfigDTO runtimeConfig;
}
