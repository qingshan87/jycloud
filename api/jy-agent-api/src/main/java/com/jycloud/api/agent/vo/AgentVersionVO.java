package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.api.agent.dto.AgentModelParamsDTO;
import com.jycloud.api.agent.dto.AgentRuntimeConfigDTO;
import com.jycloud.api.agent.entity.AgentVersion;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Agent 版本返回对象。
 */
@Data
@Schema(name = "AgentVersionVO", description = "Agent版本快照")
public class AgentVersionVO {

    @Schema(description = "Agent版本ID")
    private Long id;

    @Schema(description = "Agent定义ID")
    private Long agentId;

    @Schema(description = "Agent内版本号")
    private Integer versionNo;

    @Schema(description = "状态 0=草稿 1=当前发布 2=历史发布")
    private Integer status;

    @Schema(description = "Agent名称快照")
    private String agentNameSnapshot;

    @Schema(description = "Agent简介快照")
    private String descriptionSnapshot;

    @Schema(description = "Agent图标快照")
    private String iconSnapshot;

    @Schema(description = "模型接入配置ID")
    private Long modelConfigId;

    @Schema(description = "具体模型名称")
    private String modelName;

    @Schema(description = "模型生成参数")
    private AgentModelParamsDTO modelParams;

    @Schema(description = "系统提示词")
    private String systemPrompt;

    @Schema(description = "欢迎语")
    private String welcomeMessage;

    @Schema(description = "推荐问题")
    private List<String> suggestedPrompts;

    @Schema(description = "运行时资源限制")
    private AgentRuntimeConfigDTO runtimeConfig;

    @Schema(description = "版本核心配置SHA-256")
    private String configHash;

    @Schema(description = "发布说明")
    private String releaseNote;

    @Schema(description = "发布人ID")
    private Long publishedUid;

    @Schema(description = "发布时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime publishedTime;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * 从版本实体转换。
     *
     * @param entity Agent版本实体
     * @return 返回对象
     */
    public static AgentVersionVO from(AgentVersion entity) {
        if (entity == null) {
            return null;
        }
        AgentVersionVO vo = new AgentVersionVO();
        vo.setId(entity.getId());
        vo.setAgentId(entity.getAgentId());
        vo.setVersionNo(entity.getVersionNo());
        vo.setStatus(entity.getStatus());
        vo.setAgentNameSnapshot(entity.getAgentNameSnapshot());
        vo.setDescriptionSnapshot(entity.getDescriptionSnapshot());
        vo.setIconSnapshot(entity.getIconSnapshot());
        vo.setModelConfigId(entity.getModelConfigId());
        vo.setModelName(entity.getModelName());
        vo.setModelParams(entity.getModelParams());
        vo.setSystemPrompt(entity.getSystemPrompt());
        vo.setWelcomeMessage(entity.getWelcomeMessage());
        vo.setSuggestedPrompts(entity.getSuggestedPrompts());
        vo.setRuntimeConfig(entity.getRuntimeConfig());
        vo.setConfigHash(entity.getConfigHash());
        vo.setReleaseNote(entity.getReleaseNote());
        vo.setPublishedUid(entity.getPublishedUid());
        vo.setPublishedTime(entity.getPublishedTime());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }
}
