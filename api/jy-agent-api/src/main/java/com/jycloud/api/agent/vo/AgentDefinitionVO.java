package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.api.agent.entity.AgentDefinition;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Agent 定义列表与详情返回对象。
 */
@Data
@Schema(name = "AgentDefinitionVO", description = "Agent定义")
public class AgentDefinitionVO {

    @Schema(description = "Agent定义ID")
    private Long id;

    @Schema(description = "租户内稳定编码")
    private String agentCode;

    @Schema(description = "Agent名称")
    private String agentName;

    @Schema(description = "Agent简介")
    private String description;

    @Schema(description = "图标地址或标识")
    private String icon;

    @Schema(description = "负责人用户ID")
    private Long ownerUserId;

    @Schema(description = "负责人真实姓名")
    private String ownerUserName;

    @Schema(description = "使用范围 1=指定授权 2=租户公开")
    private Integer accessMode;

    @Schema(description = "状态 0=草稿 1=已发布 2=已停用")
    private Integer status;

    @Schema(description = "排序")
    private Integer sort;

    @Schema(description = "当前草稿版本ID，空表示没有草稿")
    private Long draftVersionId;

    @Schema(description = "当前发布版本ID")
    private Long currentVersionId;

    @Schema(description = "当前发布版本号")
    private Integer currentVersionNo;

    @Schema(description = "当前发布版本模型名称")
    private String currentModelName;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime updateTime;

    /**
     * 从定义实体转换基础字段，当前版本信息由服务层装配。
     *
     * @param entity Agent定义实体
     * @return 返回对象
     */
    public static AgentDefinitionVO from(AgentDefinition entity) {
        if (entity == null) {
            return null;
        }
        AgentDefinitionVO vo = new AgentDefinitionVO();
        vo.setId(entity.getId());
        vo.setAgentCode(entity.getAgentCode());
        vo.setAgentName(entity.getAgentName());
        vo.setDescription(entity.getDescription());
        vo.setIcon(entity.getIcon());
        vo.setOwnerUserId(entity.getOwnerUserId());
        vo.setAccessMode(entity.getAccessMode());
        vo.setStatus(entity.getStatus());
        vo.setSort(entity.getSort());
        vo.setCreateTime(entity.getCreateTime());
        vo.setUpdateTime(entity.getUpdateTime());
        return vo;
    }
}
