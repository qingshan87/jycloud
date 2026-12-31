package com.jycloud.service.agent.support;

import com.alibaba.fastjson2.JSONObject;
import com.jycloud.service.agent.config.AgentModelProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * OpenAI 兼容模型连接测试器。
 *
 * <p>只验证连接和基础对话接口，不解析或保存模型响应正文。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AgentModelConnectionTester {

    private final AgentModelProperties properties;

    /**
     * 发起一次最小模型对话请求。
     *
     * @param baseUrl 模型服务基地址
     * @param apiKey 模型 API Key
     * @param modelName 模型名称
     * @return 脱敏测试结果
     */
    public AgentModelConnectionOutcome test(String baseUrl, String apiKey, String modelName) {
        long started = System.nanoTime();
        Integer statusCode = null;
        try {
            HttpClient client = HttpClient.newBuilder()
                    .connectTimeout(properties.getConnectTimeout())
                    .build();
            JSONObject body = new JSONObject();
            body.put("model", modelName);
            body.put("stream", false);
            body.put("messages", List.of(Map.of("role", "user", "content", "Reply with OK.")));

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(chatCompletionsUrl(baseUrl)))
                    .timeout(properties.getRequestTimeout())
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(
                            body.toJSONString(), StandardCharsets.UTF_8))
                    .build();
            HttpResponse<Void> response = client.send(
                    request, HttpResponse.BodyHandlers.discarding());
            statusCode = response.statusCode();
            int durationMs = elapsedMillis(started);
            if (statusCode >= 200 && statusCode < 300) {
                return AgentModelConnectionOutcome.success(statusCode, durationMs);
            }
            return failureByStatus(statusCode, durationMs);
        } catch (HttpTimeoutException e) {
            return AgentModelConnectionOutcome.failure(
                    statusCode, elapsedMillis(started), "MODEL_TIMEOUT", "模型服务响应超时");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return AgentModelConnectionOutcome.failure(
                    statusCode, elapsedMillis(started), "MODEL_REQUEST_INTERRUPTED",
                    "模型连接测试被中断");
        } catch (IOException | IllegalArgumentException e) {
            log.warn("【Agent模型测试】连接失败: {}", e.getClass().getSimpleName());
            return AgentModelConnectionOutcome.failure(
                    statusCode, elapsedMillis(started), "MODEL_CONNECT_FAILED",
                    "无法连接模型服务，请检查服务地址和网络");
        }
    }

    private static AgentModelConnectionOutcome failureByStatus(int statusCode, int durationMs) {
        if (statusCode == 401 || statusCode == 403) {
            return AgentModelConnectionOutcome.failure(
                    statusCode, durationMs, "MODEL_AUTH_FAILED", "模型认证失败，请检查 API Key");
        }
        if (statusCode == 404) {
            return AgentModelConnectionOutcome.failure(
                    statusCode, durationMs, "MODEL_NOT_FOUND", "模型不存在或当前凭证无访问权限");
        }
        if (statusCode == 408 || statusCode == 504) {
            return AgentModelConnectionOutcome.failure(
                    statusCode, durationMs, "MODEL_TIMEOUT", "模型服务响应超时");
        }
        if (statusCode == 429) {
            return AgentModelConnectionOutcome.failure(
                    statusCode, durationMs, "MODEL_RATE_LIMITED", "模型服务触发限流");
        }
        if (statusCode >= 500) {
            return AgentModelConnectionOutcome.failure(
                    statusCode, durationMs, "MODEL_UPSTREAM_ERROR", "模型服务暂时不可用");
        }
        return AgentModelConnectionOutcome.failure(
                statusCode, durationMs, "MODEL_HTTP_ERROR",
                "模型服务返回 HTTP " + statusCode);
    }

    private static String chatCompletionsUrl(String baseUrl) {
        String normalized = baseUrl.trim().replaceAll("/+$", "");
        if (normalized.endsWith("/chat/completions")) {
            return normalized;
        }
        return normalized + "/chat/completions";
    }

    private static int elapsedMillis(long started) {
        return (int) Math.min(
                Duration.ofNanos(System.nanoTime() - started).toMillis(), Integer.MAX_VALUE);
    }
}
