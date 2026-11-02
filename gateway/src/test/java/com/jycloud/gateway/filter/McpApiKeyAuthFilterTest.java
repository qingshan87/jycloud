package com.jycloud.gateway.filter;

import com.alibaba.fastjson2.JSON;
import com.jycloud.api.mcp.constant.McpApiConstant;
import com.jycloud.api.mcp.vo.McpApiKeyIdentityVO;
import com.jycloud.gateway.properties.McpAuthProperties;
import com.jycloud.tool.common.api.ServerResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class McpApiKeyAuthFilterTest {

    @Test
    void shouldRejectMissingApiKeyBeforeRouting() {
        McpApiKeyAuthFilter filter = filter(WebClient.builder());
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/jy-mcp/mcp").build());
        AtomicBoolean invoked = new AtomicBoolean();

        filter.filter(exchange, ignored -> {
            invoked.set(true);
            return Mono.empty();
        }).block();

        assertFalse(invoked.get());
        assertTrue(exchange.getResponse().getStatusCode() == HttpStatus.UNAUTHORIZED);
    }

    @Test
    void shouldVerifyApiKeyDirectlyAndSetServerSideMarker() {
        McpApiKeyIdentityVO identity = new McpApiKeyIdentityVO();
        identity.setId(9L);
        identity.setUserId(10L);
        identity.setUserName("tester");
        identity.setTenantId("000000");
        identity.setStatus(1);
        WebClient.Builder builder = WebClient.builder().exchangeFunction(request ->
                Mono.just(ClientResponse.create(HttpStatus.OK)
                        .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                        .body(JSON.toJSONString(ServerResponse.successData(identity)))
                        .build()));
        McpApiKeyAuthFilter filter = filter(builder);
        String apiKey = "jymk_0123456789abcdef0123456789abcdef";
        MockServerWebExchange exchange = MockServerWebExchange.from(
                MockServerHttpRequest.get("/jy-mcp/mcp")
                        .header(McpApiConstant.API_KEY_HEADER, apiKey)
                        .build());
        AtomicBoolean invoked = new AtomicBoolean();

        filter.filter(exchange, authenticated -> {
            invoked.set(true);
            assertTrue(authenticated.getRequest().getHeaders()
                    .containsHeader("Authorization"));
            assertFalse(authenticated.getRequest().getHeaders()
                    .containsHeader(McpApiConstant.API_KEY_HEADER));
            assertTrue(Boolean.TRUE.equals(
                    authenticated.getAttribute(AuthGlobalFilter.MCP_AUTHENTICATED_ATTR)));
            return Mono.empty();
        }).block();

        assertTrue(invoked.get());
    }

    private McpApiKeyAuthFilter filter(WebClient.Builder builder) {
        McpAuthProperties properties = new McpAuthProperties();
        return new McpApiKeyAuthFilter(properties, builder);
    }
}
