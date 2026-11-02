package com.jycloud.web.mcp.runtime.registry;

import com.alibaba.fastjson2.JSONObject;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.api.mcp.entity.json.ParamField;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import com.jycloud.api.mcp.entity.json.ResultField;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class McpToolSchemaCompilerTest {

    @Test
    void shouldCompileFlatParameterSchema() {
        McpTool tool = new McpTool();
        tool.setDescription("查询用户");
        tool.setParamFields(List.of(
                field("userId", "integer", "用户ID", true),
                field("keyword", "string", "名称关键字", false)));

        JSONObject schema = JSONObject.parseObject(McpToolSchemaCompiler.compile(tool));

        assertEquals("object", schema.getString("type"));
        assertEquals("integer", schema.getJSONObject("properties")
                .getJSONObject("userId").getString("type"));
        assertEquals("userId", schema.getJSONArray("required").getString(0));
    }

    @Test
    void shouldRenderResponseFields() {
        McpTool tool = new McpTool();
        tool.setDescription("查询用户");
        ResultField username = new ResultField();
        username.setFieldEn("username");
        username.setFieldName("账号");
        username.setValueType("string");
        ResponseSpec responseSpec = new ResponseSpec();
        responseSpec.setNotes("单条结果");
        responseSpec.setFields(List.of(username));
        tool.setResponseSpec(responseSpec);

        String description = McpToolSchemaCompiler.renderDescription(tool);

        assertTrue(description.contains("【返回字段】"));
        assertTrue(description.contains("username"));
    }

    private ParamField field(String name, String valueType, String description, boolean required) {
        ParamField field = new ParamField();
        field.setFieldEn(name);
        field.setFieldType("field");
        field.setValueType(valueType);
        field.setDescription(description);
        field.setRequired(required ? (byte) 1 : (byte) 0);
        return field;
    }
}
