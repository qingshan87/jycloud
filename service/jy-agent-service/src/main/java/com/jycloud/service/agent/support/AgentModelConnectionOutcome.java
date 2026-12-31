package com.jycloud.service.agent.support;

/**
 * 模型连接测试结果。
 *
 * @param success 是否成功
 * @param httpStatus 上游 HTTP 状态码
 * @param durationMs 耗时毫秒
 * @param errorCode 脱敏错误码
 * @param errorMessage 脱敏错误摘要
 */
public record AgentModelConnectionOutcome(
        boolean success,
        Integer httpStatus,
        int durationMs,
        String errorCode,
        String errorMessage) {

    public static AgentModelConnectionOutcome success(int httpStatus, int durationMs) {
        return new AgentModelConnectionOutcome(true, httpStatus, durationMs, null, null);
    }

    public static AgentModelConnectionOutcome failure(
            Integer httpStatus, int durationMs, String errorCode, String errorMessage) {
        return new AgentModelConnectionOutcome(
                false, httpStatus, durationMs, errorCode, errorMessage);
    }
}
