package com.jycloud.api.agent.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.api.agent.entity.AgentModelTest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 本次模型连接测试结果。
 */
@Data
@Schema(name = "AgentModelTestResultVO", description = "模型连接测试结果")
public class AgentModelTestResultVO {

    @Schema(description = "测试记录ID")
    private Long recordId;

    @Schema(description = "测试使用的模型名称")
    private String modelName;

    @Schema(description = "是否测试成功")
    private boolean success;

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

    @Schema(description = "测试时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime testTime;

    public static AgentModelTestResultVO from(AgentModelTest record) {
        AgentModelTestResultVO vo = new AgentModelTestResultVO();
        vo.setRecordId(record.getId());
        vo.setModelName(record.getModelName());
        vo.setSuccess(Integer.valueOf(1).equals(record.getResult()));
        vo.setResult(record.getResult());
        vo.setHttpStatus(record.getHttpStatus());
        vo.setDurationMs(record.getDurationMs());
        vo.setErrorCode(record.getErrorCode());
        vo.setErrorMessage(record.getErrorMessage());
        vo.setTestTime(record.getCreateTime());
        return vo;
    }
}
