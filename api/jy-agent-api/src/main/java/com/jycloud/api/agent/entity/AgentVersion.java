package com.jycloud.api.agent.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.Fastjson2TypeHandler;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.api.agent.dto.AgentModelParamsDTO;
import com.jycloud.api.agent.dto.AgentRuntimeConfigDTO;
import com.jycloud.tool.common.base.TenantEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Agent 不可变版本快照。
 */
@Getter
@Setter
@EqualsAndHashCode(callSuper = true)
@TableName(value = "t_agent_version", autoResultMap = true)
@Schema(name = "AgentVersion", description = "Agent不可变版本快照")
public class AgentVersion extends TenantEntity {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "Agent定义ID")
    @TableField("agent_id")
    private Long agentId;

    @Schema(description = "Agent内版本号")
    @TableField("version_no")
    private Integer versionNo;

    @Schema(description = "状态 0=草稿 1=当前发布 2=历史发布")
    @TableField("status")
    private Integer status;

    @Schema(description = "Agent名称快照")
    @TableField("agent_name_snapshot")
    private String agentNameSnapshot;

    @Schema(description = "Agent简介快照")
    @TableField(value = "description_snapshot", updateStrategy = FieldStrategy.ALWAYS)
    private String descriptionSnapshot;

    @Schema(description = "Agent图标快照")
    @TableField(value = "icon_snapshot", updateStrategy = FieldStrategy.ALWAYS)
    private String iconSnapshot;

    @Schema(description = "模型接入配置ID")
    @TableField("model_config_id")
    private Long modelConfigId;

    @Schema(description = "具体模型名称")
    @TableField("model_name")
    private String modelName;

    @Schema(description = "模型生成参数")
    @TableField(value = "model_params", typeHandler = Fastjson2TypeHandler.class)
    private AgentModelParamsDTO modelParams;

    @Schema(description = "系统提示词")
    @TableField("system_prompt")
    private String systemPrompt;

    @Schema(description = "欢迎语")
    @TableField(value = "welcome_message", updateStrategy = FieldStrategy.ALWAYS)
    private String welcomeMessage;

    @Schema(description = "推荐问题")
    @TableField(value = "suggested_prompts", typeHandler = Fastjson2TypeHandler.class,
            updateStrategy = FieldStrategy.ALWAYS)
    private List<String> suggestedPrompts;

    @Schema(description = "运行时资源限制")
    @TableField(value = "runtime_config", typeHandler = Fastjson2TypeHandler.class)
    private AgentRuntimeConfigDTO runtimeConfig;

    @Schema(description = "版本核心配置SHA-256")
    @TableField("config_hash")
    private String configHash;

    @Schema(description = "发布说明")
    @TableField(value = "release_note", updateStrategy = FieldStrategy.ALWAYS)
    private String releaseNote;

    @Schema(description = "发布人ID")
    @TableField("published_uid")
    private Long publishedUid;

    @Schema(description = "发布时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    @TableField("published_time")
    private LocalDateTime publishedTime;

}
