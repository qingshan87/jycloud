package com.jycloud.api.mcp.entity.json;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.Map;

/**
 * 上游调用配置，对应 t_mcp_tool.upstream_config。
 */
@Data
@Schema(name = "UpstreamConfig", description = "上游调用配置")
public class UpstreamConfig {

    @Schema(description = "静态请求头，值支持 ${} 引用配置项")
    private Map<String, String> headers;

    @Schema(description = "固定 query 参数")
    private Map<String, Object> fixedQuery;

    @Schema(description = "调用超时（毫秒）")
    private Integer timeoutMs;

    @Schema(description = "重试次数 0~2")
    private Integer retry;

    @Schema(description = "是否校验上游证书")
    private Boolean verifySsl;
}
