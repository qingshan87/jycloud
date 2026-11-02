package com.jycloud.web.mcp.runtime.invoke;

import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class McpResponseResolverTest {

    @Test
    void shouldUnwrapSuccessfulResponse() {
        McpTool tool = new McpTool();
        ResponseSpec spec = new ResponseSpec();
        spec.setSuccessField("code");
        spec.setSuccessValue(200);
        spec.setUnwrapPath("data");
        spec.setMessageField("msg");
        tool.setResponseSpec(spec);
        McpUpstreamResponse response = response(200,
                "{\"code\":200,\"msg\":\"ok\",\"data\":{\"username\":\"tester\"}}");

        assertEquals("{\"username\":\"tester\"}", McpResponseResolver.resolve(tool, response));
    }

    @Test
    void shouldRejectBusinessFailure() {
        McpTool tool = new McpTool();
        ResponseSpec spec = new ResponseSpec();
        spec.setSuccessField("code");
        spec.setSuccessValue(200);
        spec.setMessageField("msg");
        tool.setResponseSpec(spec);
        McpUpstreamResponse response = response(200,
                "{\"code\":500,\"msg\":\"用户不存在\"}");

        assertThrows(McpToolCallException.class, () -> McpResponseResolver.resolve(tool, response));
    }

    private McpUpstreamResponse response(int status, String body) {
        return new McpUpstreamResponse(status, "application/json", null,
                body.getBytes(StandardCharsets.UTF_8));
    }
}
