package com.jycloud.service.agent.support;

import com.jycloud.service.agent.config.AgentModelProperties;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 模型连接测试器测试。
 */
class AgentModelConnectionTesterTest {

    private HttpServer server;
    private AgentModelConnectionTester tester;
    private final AtomicReference<String> path = new AtomicReference<>();
    private final AtomicReference<String> authorization = new AtomicReference<>();
    private final AtomicReference<String> body = new AtomicReference<>();

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", this::handle);
        server.start();

        AgentModelProperties properties = new AgentModelProperties();
        properties.setConnectTimeout(Duration.ofSeconds(2));
        properties.setRequestTimeout(Duration.ofSeconds(5));
        tester = new AgentModelConnectionTester(properties);
    }

    @AfterEach
    void tearDown() {
        server.stop(0);
    }

    @Test
    void shouldReportSuccessForOpenAiCompatibleEndpoint() {
        AgentModelConnectionOutcome outcome = tester.test(
                baseUrl(), "Bearer-valid", "qwen-max");

        assertThat(outcome.success()).isTrue();
        assertThat(outcome.httpStatus()).isEqualTo(200);
        assertThat(path.get()).isEqualTo("/v1/chat/completions");
        assertThat(authorization.get()).isEqualTo("Bearer Bearer-valid");
        assertThat(body.get()).contains("\"model\":\"qwen-max\"");
    }

    @Test
    void shouldMapUnauthorizedResponseToSafeError() {
        AgentModelConnectionOutcome outcome = tester.test(
                baseUrl(), "invalid", "qwen-max");

        assertThat(outcome.success()).isFalse();
        assertThat(outcome.httpStatus()).isEqualTo(401);
        assertThat(outcome.errorCode()).isEqualTo("MODEL_AUTH_FAILED");
        assertThat(outcome.errorMessage()).doesNotContain("invalid");
    }

    private String baseUrl() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1/";
    }

    private void handle(HttpExchange exchange) throws IOException {
        path.set(exchange.getRequestURI().getPath());
        authorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
        body.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        int status = "Bearer Bearer-valid".equals(authorization.get()) ? 200 : 401;
        byte[] response = status == 200
                ? "{\"choices\":[{\"message\":{\"content\":\"OK\"}}]}"
                        .getBytes(StandardCharsets.UTF_8)
                : "{}".getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, response.length);
        exchange.getResponseBody().write(response);
        exchange.close();
    }
}
