package com.jycloud.tool.http;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 内部 HTTP 客户端请求头透传测试。
 */
class UserContextRequestInterceptorTest {

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void shouldKeepClientAcceptHeaderWhenInboundRequestIsSse() throws Exception {
        MockHttpServletRequest inbound = new MockHttpServletRequest();
        inbound.addHeader(HttpHeaders.ACCEPT, MediaType.TEXT_EVENT_STREAM_VALUE);
        inbound.addHeader(HttpHeaders.AUTHORIZATION, "test-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(inbound));

        MockClientHttpRequest outbound =
                new MockClientHttpRequest(HttpMethod.GET, URI.create("http://jy-user/client/test"));
        outbound.getHeaders().setAccept(List.of(MediaType.APPLICATION_JSON));

        new UserContextRequestInterceptor()
                .intercept(outbound, new byte[0], (request, body) ->
                        new MockClientHttpResponse(new byte[0], HttpStatus.OK));

        assertThat(outbound.getHeaders().getAccept()).containsExactly(MediaType.APPLICATION_JSON);
        assertThat(outbound.getHeaders().getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("test-token");
    }
}
