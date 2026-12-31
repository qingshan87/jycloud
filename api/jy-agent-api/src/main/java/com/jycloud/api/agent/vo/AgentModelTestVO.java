package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.api.agent.entity.AgentModelTest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 模型连接测试记录返回对象。
 */
@Data
@Schema(name = "AgentModelTestVO", description = "模型连接测试记录")
public class AgentModelTestVO {

    @Schema(description = "测试记录ID")
    private Long id;

    @Schema(description = "模型接入配置ID")
    private Long modelConfigId;

    @Schema(description = "测试使用的模型名称")
    private String modelName;

    @Schema(description = "测试结果 0=失败 1=成功")
    private Integer result;

    @Schema(description = "上游服务HTTP状态码")
    private Integer httpStatus;

    @Schema(description = "测试耗时，单位毫秒")
    private Integer durationMs;

    @Schema(description = "脱敏错误码")
    private String errorCode;

    @Schema(description = "脱敏错误摘要")
    private String errorMessage;

    @Schema(description = "测试人ID")
    private Long createUid;

    @Schema(description = "测试时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;

    public static AgentModelTestVO from(AgentModelTest entity) {
        if (entity == null) {
            return null;
        }
        AgentModelTestVO vo = new AgentModelTestVO();
        vo.setId(entity.getId());
        vo.setModelConfigId(entity.getModelConfigId());
        vo.setModelName(entity.getModelName());
        vo.setResult(entity.getResult());
        vo.setHttpStatus(entity.getHttpStatus());
        vo.setDurationMs(entity.getDurationMs());
        vo.setErrorCode(entity.getErrorCode());
        vo.setErrorMessage(entity.getErrorMessage());
        vo.setCreateUid(entity.getCreateUid());
        vo.setCreateTime(entity.getCreateTime());
        return vo;
    }
}
