package com.jycloud.api.agent.vo;

import com.jycloud.api.agent.entity.AgentModelConfig;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

/**
 * Agent 配置时可选已发布模型接入配置。
 */
@Data
@Schema(name = "AgentModelConfigOptionVO", description = "可选模型接入配置")
public class AgentModelConfigOptionVO {

    @Schema(description = "模型接入配置ID")
    private Long id;

    @Schema(description = "租户内稳定编码")
    private String configCode;

    @Schema(description = "配置名称")
    private String configName;

    @Schema(description = "接入协议 1=OpenAI兼容")
    private Integer protocol;

    @Schema(description = "允许绑定的模型名称列表")
    private List<String> allowedModels;

    public static AgentModelConfigOptionVO from(AgentModelConfig entity) {
        if (entity == null) {
            return null;
        }
        AgentModelConfigOptionVO vo = new AgentModelConfigOptionVO();
        vo.setId(entity.getId());
        vo.setConfigCode(entity.getConfigCode());
        vo.setConfigName(entity.getConfigName());
        vo.setProtocol(entity.getProtocol());
        vo.setAllowedModels(entity.getAllowedModels());
        return vo;
    }
}
