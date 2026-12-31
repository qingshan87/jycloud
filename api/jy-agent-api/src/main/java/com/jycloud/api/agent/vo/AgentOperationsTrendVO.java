package com.jycloud.api.agent.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 智能体运营趋势。
 */
@Data
@Schema(name = "AgentOperationsTrendVO", description = "智能体运营趋势")
public class AgentOperationsTrendVO {

    @Schema(description = "时间桶")
    private String timeBucket;

    @Schema(description = "活跃会话数")
    private Long sessionCount;

    @Schema(description = "运行次数")
    private Long runCount;
}
