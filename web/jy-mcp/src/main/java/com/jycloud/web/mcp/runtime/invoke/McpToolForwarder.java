package com.jycloud.web.mcp.runtime.invoke;

import com.alibaba.fastjson2.JSON;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.api.mcp.entity.json.UpstreamConfig;
import com.jycloud.tool.common.constant.TokenConstant;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.web.mcp.runtime.audit.McpCallLogAuditor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Slf4j
@Component
public class McpToolForwarder {

    private static final Pattern UNRESOLVED_REFERENCE = Pattern.compile("\\$\\{[^}]+}");
    private static final Set<Integer> RETRYABLE_STATUS = Set.of(502, 503, 504);
    private static final long RETRY_BACKOFF_MS = 300L;

    private final RestClient internalClient;
    private final RestClient externalClient;
    private final Environment environment;
    private final McpCallLogAuditor auditor;

    public McpToolForwarder(
            @Qualifier("mcpInternalRestClientBuilder") RestClient.Builder internalBuilder,
            @Qualifier("mcpExternalRestClientBuilder") RestClient.Builder externalBuilder,
            Environment environment,
            McpCallLogAuditor auditor) {
        this.internalClient = internalBuilder.build();
        this.externalClient = externalBuilder.build();
        this.environment = environment;
        this.auditor = auditor;
    }

    public String invoke(McpTool tool, Map<String, Object> arguments) {
        long startedAt = System.currentTimeMillis();
        Integer httpStatus = null;
        String result = null;
        Throwable failure = null;
        try {
            checkAuthType(tool);
            McpUpstreamRequest request = McpRequestBuilder.build(tool, arguments);
            URI uri = URI.create(baseUrl(tool) + request.path()
                    + queryString(mergeFixedQuery(tool, request.query())));
            int maxAttempts = "GET".equalsIgnoreCase(tool.getHttpMethod()) ? 2 : 1;
            for (int attempt = 1; attempt <= maxAttempts; attempt++) {
                try {
                    McpUpstreamResponse response = exchange(tool, request, uri);
                    httpStatus = response.status();
                    if (attempt < maxAttempts && RETRYABLE_STATUS.contains(response.status())) {
                        backoff();
                        continue;
                    }
                    result = McpResponseResolver.resolve(tool, response);
                    return result;
                } catch (Exception e) {
                    if (attempt < maxAttempts && isTransportFailure(e)) {
                        backoff();
                        continue;
                    }
                    throw e instanceof McpToolCallException callException
                            ? callException
                            : new McpToolCallException("调用上游失败：" + e.getMessage(), e);
                }
            }
            throw new McpToolCallException("调用上游失败：重试后仍未取到响应");
        } catch (RuntimeException e) {
            failure = e;
            throw e;
        } finally {
            auditor.recordInvocation(tool, arguments, httpStatus,
                    System.currentTimeMillis() - startedAt, result, failure);
        }
    }

    private McpUpstreamResponse exchange(McpTool tool, McpUpstreamRequest request, URI uri) {
        RestClient client = isExternal(tool) ? externalClient : internalClient;
        RestClient.RequestBodySpec spec = client
                .method(HttpMethod.valueOf(StringUtils.upperCase(tool.getHttpMethod())))
                .uri(uri);
        headers(tool).forEach(spec::header);
        request.headers().forEach(spec::header);
        if (authType(tool) == 1 && isExternal(tool)) {
            String token = UserContext.getToken();
            if (StringUtils.isBlank(token)) {
                throw new McpToolCallException("调用外部 API 需要平台 token，但当前上下文没有 token");
            }
            spec.header(TokenConstant.TOKEN, token);
        }
        if (request.form() != null) {
            spec.contentType(MediaType.APPLICATION_FORM_URLENCODED);
            spec.body(formBody(request.form()));
        } else if (request.body() != null) {
            spec.contentType(MediaType.APPLICATION_JSON);
            spec.body(JSON.toJSONString(request.body()));
        }
        return spec.exchange((req, res) -> new McpUpstreamResponse(
                res.getStatusCode().value(),
                res.getHeaders().getFirst(HttpHeaders.CONTENT_TYPE),
                res.getHeaders().getFirst(HttpHeaders.CONTENT_DISPOSITION),
                res.getBody() == null ? new byte[0] : res.getBody().readAllBytes()));
    }

    private void checkAuthType(McpTool tool) {
        int authType = authType(tool);
        if (authType < 0 || authType > 2) {
            throw new McpToolCallException("工具鉴权配置不受支持：" + authType);
        }
        UpstreamConfig config = tool.getUpstreamConfig();
        if (authType == 2 && (config == null || config.getHeaders() == null
                || config.getHeaders().isEmpty())) {
            throw new McpToolCallException("静态请求头鉴权需要配置 upstreamConfig.headers");
        }
        if (config != null && Boolean.FALSE.equals(config.getVerifySsl())) {
            throw new McpToolCallException("当前版本不支持跳过 SSL 证书校验");
        }
    }

    private Map<String, String> headers(McpTool tool) {
        UpstreamConfig config = tool.getUpstreamConfig();
        Map<String, String> rawHeaders = config == null ? null : config.getHeaders();
        if (rawHeaders == null || rawHeaders.isEmpty()) {
            return Map.of();
        }
        Map<String, String> result = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : rawHeaders.entrySet()) {
            String value = environment.resolvePlaceholders(StringUtils.defaultString(
                    entry.getValue()));
            if (UNRESOLVED_REFERENCE.matcher(value).find()) {
                throw new McpToolCallException("静态请求头 " + entry.getKey() + " 引用的配置项不存在");
            }
            result.put(entry.getKey(), value);
        }
        return result;
    }

    private Map<String, String> mergeFixedQuery(McpTool tool, Map<String, String> query) {
        Map<String, String> merged = new LinkedHashMap<>(query == null ? Map.of() : query);
        UpstreamConfig config = tool.getUpstreamConfig();
        Map<String, Object> fixedQuery = config == null ? null : config.getFixedQuery();
        if (fixedQuery != null) {
            fixedQuery.forEach((key, value) -> merged.put(key,
                    URLEncoder.encode(String.valueOf(value), StandardCharsets.UTF_8)));
        }
        return merged;
    }

    private String queryString(Map<String, String> query) {
        if (query == null || query.isEmpty()) {
            return "";
        }
        StringBuilder builder = new StringBuilder("?");
        query.forEach((key, value) -> {
            if (builder.length() > 1) {
                builder.append('&');
            }
            builder.append(key).append('=').append(value);
        });
        return builder.toString();
    }

    private MultiValueMap<String, String> formBody(Map<String, String> form) {
        MultiValueMap<String, String> result = new LinkedMultiValueMap<>();
        form.forEach(result::add);
        return result;
    }

    private String baseUrl(McpTool tool) {
        if (isExternal(tool)) {
            return StringUtils.stripEnd(tool.getBaseUrl(), "/");
        }
        return "http://" + tool.getTargetService();
    }

    private boolean isExternal(McpTool tool) {
        return tool.getTargetType() != null && tool.getTargetType() == (byte) 2;
    }

    private int authType(McpTool tool) {
        return tool.getAuthType() == null ? 1 : tool.getAuthType();
    }

    private boolean isTransportFailure(Exception e) {
        return e instanceof ResourceAccessException || e.getCause() instanceof IOException;
    }

    private void backoff() {
        try {
            Thread.sleep(RETRY_BACKOFF_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
