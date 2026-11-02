package com.jycloud.gateway.filter;

import com.alibaba.fastjson2.JSON;
import com.jycloud.api.mcp.constant.McpApiConstant;
import com.jycloud.api.mcp.dto.McpApiKeyVerifyDTO;
import com.jycloud.api.mcp.vo.McpApiKeyIdentityVO;
import com.jycloud.gateway.properties.McpAuthProperties;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.HeaderConstant;
import com.jycloud.tool.common.constant.TokenConstant;
import com.jycloud.tool.common.util.JWTUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.util.List;

@Slf4j
@Component
public class McpApiKeyAuthFilter implements GlobalFilter, Ordered {

    private static final AntPathMatcher PATH_MATCHER = new AntPathMatcher();
    private static final int MAX_CLIENT_LENGTH = 64;

    private final McpAuthProperties properties;
    private final WebClient webClient;

    public McpApiKeyAuthFilter(McpAuthProperties properties, WebClient.Builder webClientBuilder) {
        this.properties = properties;
        this.webClient = webClientBuilder.baseUrl(properties.getServiceUrl()).build();
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String rawPath = exchange.getRequest().getURI().getRawPath();
        if (!properties.isEnabled() || !isMcpPath(rawPath)
                || HttpMethod.OPTIONS.equals(exchange.getRequest().getMethod())) {
            return chain.filter(exchange);
        }
        String apiKey = StringUtils.trimToNull(exchange.getRequest().getHeaders().getFirst(McpApiConstant.API_KEY_HEADER));
        if (apiKey == null) {
            return unauthorized(exchange, "缺少 API Key");
        }
        return queryIdentity(apiKey)
                .flatMap(identity -> authenticate(exchange, chain, identity))
                .switchIfEmpty(unauthorized(exchange, "API Key 无效或已失效"));
    }

    private Mono<McpApiKeyIdentityVO> queryIdentity(String apiKey) {
        return webClient
                .get()
                .uri(uriBuilder -> uriBuilder.path(McpApiConstant.API_KEY_VERIFY_PATH)
                        .queryParam("apiKey", apiKey).build())
                .retrieve()
                .bodyToMono(new ParameterizedTypeReference<ServerResponse<McpApiKeyIdentityVO>>() {
                })
                .timeout(properties.getTimeout())
                .flatMap(response -> ServerResponse.isSuccess(response)
                        && response.getData() != null ? Mono.just(response.getData()) : Mono.empty())
                .onErrorResume(e -> {
                    log.warn("【MCP认证】校验 API Key 失败: {}", e.getMessage());
                    return Mono.empty();
                });
    }

    private Mono<Void> authenticate(ServerWebExchange exchange, GatewayFilterChain chain,
                                    McpApiKeyIdentityVO identity) {
        if (identity == null || identity.getId() == null || identity.getUserId() == null
                || StringUtils.isBlank(identity.getTenantId())) {
            return unauthorized(exchange, "API Key 无效或已失效");
        }
        String userName = StringUtils.defaultIfBlank(
                identity.getUserName(), String.valueOf(identity.getUserId()));
        String token = JWTUtil.encryptToken(JWTUtil.createToken(
                userName, String.valueOf(identity.getUserId()), identity.getTenantId()));
        if (StringUtils.isBlank(token)) {
            return unauthorized(exchange, "访问令牌生成失败");
        }

        String clientName = resolveClient(
                exchange.getRequest().getHeaders().getFirst(McpApiConstant.CLIENT_HEADER),
                exchange.getRequest().getHeaders().getFirst("User-Agent"));
        ServerHttpRequest request = exchange.getRequest().mutate()
                .headers(headers -> {
                    headers.remove(McpApiConstant.API_KEY_HEADER);
                    headers.set(TokenConstant.TOKEN, token);
                    headers.set(HeaderConstant.TENANT_ID, identity.getTenantId());
                    headers.set(McpApiConstant.API_KEY_ID_HEADER, String.valueOf(identity.getId()));
                    headers.set(McpApiConstant.CLIENT_HEADER, clientName);
                })
                .build();
        ServerWebExchange authenticated = exchange.mutate().request(request).build();
        authenticated.getAttributes().put(AuthGlobalFilter.MCP_AUTHENTICATED_ATTR, Boolean.TRUE);
        return chain.filter(authenticated);
    }

    private boolean isMcpPath(String path) {
        if (StringUtils.isBlank(path)) {
            return false;
        }
        List<String> patterns = properties.getPathPatterns();
        return patterns != null && patterns.stream()
                .filter(StringUtils::isNotBlank)
                .anyMatch(pattern -> PATH_MATCHER.match(pattern.trim(), path));
    }

    private String resolveClient(String headerClient, String userAgent) {
        String value = StringUtils.trimToNull(headerClient);
        if (value == null) {
            value = StringUtils.trimToNull(userAgent);
        }
        if (value == null) {
            return "unknown";
        }
        int end = 0;
        while (end < value.length() && value.charAt(end) != '/' && value.charAt(end) != ' ') {
            end++;
        }
        return StringUtils.abbreviate(value.substring(0, end).toLowerCase(), MAX_CLIENT_LENGTH);
    }

    private Mono<Void> unauthorized(ServerWebExchange exchange, String message) {
        ServerHttpResponse response = exchange.getResponse();
        if (response.isCommitted()) {
            return Mono.error(new IllegalStateException("响应已提交，无法写入401"));
        }
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        String body = JSON.toJSONString(
                ServerResponse.errorCodeMsg(ResponseCode.UNAUTHORIZED.getCode(), message));
        return response.writeWith(Mono.fromSupplier(() -> {
            DataBufferFactory factory = response.bufferFactory();
            return factory.wrap(body.getBytes(StandardCharsets.UTF_8));
        }));
    }

    @Override
    public int getOrder() {
        return -200;
    }
}
