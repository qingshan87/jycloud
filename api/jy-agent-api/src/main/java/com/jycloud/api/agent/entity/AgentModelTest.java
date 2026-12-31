package com.jycloud.api.agent.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.jycloud.tool.common.base.TenantEntity;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 模型接入配置连接测试记录。
 *
 * <p>追加型审计记录，不保存 API Key、完整请求和完整响应。
 */
@Getter
@Setter
@TableName("t_agent_model_test")
@Schema(name = "AgentModelTest", description = "模型接入配置连接测试记录")
public class AgentModelTest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Schema(description = "主键")
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    private Long id;

    @Schema(description = "模型接入配置ID")
    @TableField("model_config_id")
    private Long modelConfigId;

    @Schema(description = "测试模型名称")
    @TableField("model_name")
    private String modelName;

    @Schema(description = "测试结果 0=失败 1=成功")
    @TableField("result")
    private Integer result;

    @Schema(description = "上游HTTP状态码")
    @TableField("http_status")
    private Integer httpStatus;

    @Schema(description = "测试耗时毫秒")
    @TableField("duration_ms")
    private Integer durationMs;

    @Schema(description = "脱敏错误码")
    @TableField("error_code")
    private String errorCode;

    @Schema(description = "脱敏错误摘要")
    @TableField("error_message")
    private String errorMessage;

    @Schema(description = "租户ID")
    @TableField(value = "tenant_id", fill = FieldFill.INSERT)
    private String tenantId;

    @Schema(description = "测试人ID")
    private Long createUid;

    @Schema(description = "测试时间")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;
}
