package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.api.agent.entity.AgentAccessGrant;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * Agent 授权对象返回信息。
 */
@Data
@Schema(name = "AgentAccessGrantVO", description = "Agent授权对象")
public class AgentAccessGrantVO {

    @Schema(description = "授权记录ID")
    private Long id;

    @Schema(description = "授权对象类型 1=用户 2=角色 3=部门")
    private Integer subjectType;

    @Schema(description = "授权对象ID")
    private Long subjectId;

    @Schema(description = "授权对象名称")
    private String subjectName;

    @Schema(description = "创建时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    public static AgentAccessGrantVO from(AgentAccessGrant entity) {
        if (entity == null) {
            return null;
        }
        AgentAccessGrantVO vo = new AgentAccessGrantVO();
        vo.setId(entity.getId());
        vo.setSubjectType(entity.getSubjectType());
        vo.setSubjectId(entity.getSubjectId());
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }
}
