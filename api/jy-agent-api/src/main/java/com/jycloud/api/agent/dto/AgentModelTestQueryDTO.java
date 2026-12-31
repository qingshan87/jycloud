package com.jycloud.api.agent.dto;

import com.jycloud.tool.common.base.QueryRequest;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

/**
 * 模型连接测试记录分页查询请求。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@Schema(description = "模型连接测试记录分页查询请求")
public class AgentModelTestQueryDTO extends QueryRequest {

    @Schema(description = "模型接入配置ID")
    private Long modelConfigId;

    @Schema(description = "测试结果 0=失败 1=成功")
    private Integer result;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "开始时间")
    private LocalDateTime startTime;

    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "结束时间")
    private LocalDateTime endTime;
}
