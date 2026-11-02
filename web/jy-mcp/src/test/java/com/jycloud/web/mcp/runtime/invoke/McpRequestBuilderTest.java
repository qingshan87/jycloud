package com.jycloud.web.mcp.runtime.invoke;

import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.api.mcp.entity.json.ParamField;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class McpRequestBuilderTest {

    @Test
    void shouldBuildPathAndQuery() {
        McpTool tool = tool("GET", "/users/{userId}");
        tool.setParamFields(List.of(
                field("userId", "path", "integer", true),
                field("keyword", "query", "string", false)));

        McpUpstreamRequest request = McpRequestBuilder.build(tool,
                Map.of("userId", 7, "keyword", "张 三"));

        assertEquals("/users/7", request.path());
        assertEquals("%E5%BC%A0+%E4%B8%89", request.query().get("keyword"));
    }

    @Test
    void shouldRejectMissingRequiredField() {
        McpTool tool = tool("GET", "/users/{userId}");
        tool.setParamFields(List.of(field("userId", "path", "integer", true)));

        assertThrows(McpToolCallException.class, () -> McpRequestBuilder.build(tool, Map.of()));
    }

    private McpTool tool(String method, String template) {
        McpTool tool = new McpTool();
        tool.setHttpMethod(method);
        tool.setUrlTemplate(template);
        tool.setContentType("JSON");
        return tool;
    }

    private ParamField field(String name, String position, String valueType, boolean required) {
        ParamField field = new ParamField();
        field.setFieldEn(name);
        field.setFieldType("field");
        field.setPosition(position);
        field.setValueType(valueType);
        field.setRequired(required ? (byte) 1 : (byte) 0);
        return field;
    }
}
