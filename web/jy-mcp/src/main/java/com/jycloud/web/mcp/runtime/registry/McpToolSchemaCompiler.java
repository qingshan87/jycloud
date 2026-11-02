package com.jycloud.web.mcp.runtime.registry;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.api.mcp.entity.json.ParamField;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import com.jycloud.api.mcp.entity.json.ResultField;
import org.apache.commons.lang3.StringUtils;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 将控制面维护的 param_fields 字段树编译为 MCP inputSchema，并渲染返回字段说明。
 */
public final class McpToolSchemaCompiler {

    private McpToolSchemaCompiler() {
    }

    public static String compile(McpTool tool) {
        JSONObject schema = new JSONObject();
        schema.put("type", "object");
        JSONObject properties = new JSONObject();
        JSONArray required = new JSONArray();

        if (tool.getParamFields() != null) {
            for (ParamField field : tool.getParamFields()) {
                compileField(field, properties, required);
            }
        }
        schema.put("properties", properties);
        schema.put("required", required);
        schema.put("additionalProperties", false);
        return schema.toJSONString();
    }

    public static String renderDescription(McpTool tool) {
        StringBuilder builder = new StringBuilder(StringUtils.defaultString(tool.getDescription()));
        ResponseSpec responseSpec = tool.getResponseSpec();
        if (responseSpec == null) {
            return builder.toString();
        }
        String notes = responseSpec.getNotes();
        List<ResultField> fields = responseSpec.getFields();
        if (StringUtils.isNotBlank(notes)) {
            builder.append("\n\n说明：").append(notes);
        }
        if (fields != null && !fields.isEmpty()) {
            builder.append("\n\n【返回字段】");
            appendResponseFields(builder, fields, "");
        }
        return builder.toString();
    }

    private static void compileField(ParamField field, JSONObject properties, JSONArray required) {
        if (field == null) {
            return;
        }
        String name = field.getFieldEn();
        if (StringUtils.isBlank(name)) {
            return;
        }
        String kind = StringUtils.defaultIfBlank(field.getFieldType(), "field");
        JSONObject property = new JSONObject();
        property.put("description", StringUtils.defaultString(field.getDescription()));

        if ("map".equals(kind)) {
            property.put("type", "object");
            JSONObject childrenProperties = new JSONObject();
            JSONArray childrenRequired = new JSONArray();
            for (ParamField child : field.getChildren()) {
                compileField(child, childrenProperties, childrenRequired);
            }
            property.put("properties", childrenProperties);
            property.put("required", childrenRequired);
            property.put("additionalProperties", false);
        } else if ("table".equals(kind)) {
            property.put("type", "array");
            if (field.getChildren() == null || field.getChildren().isEmpty()) {
                property.put("items", new JSONObject(Map.of("type", jsonType(field.getValueType()))));
            } else {
                JSONObject itemSchema = new JSONObject();
                itemSchema.put("type", "object");
                JSONObject childrenProperties = new JSONObject();
                JSONArray childrenRequired = new JSONArray();
                for (ParamField child : field.getChildren()) {
                    compileField(child, childrenProperties, childrenRequired);
                }
                itemSchema.put("properties", childrenProperties);
                itemSchema.put("required", childrenRequired);
                itemSchema.put("additionalProperties", false);
                property.put("items", itemSchema);
            }
        } else {
            property.put("type", jsonType(field.getValueType()));
        }

        if (field.getDefaultValue() != null) {
            property.put("default", field.getDefaultValue());
        }
        if (StringUtils.isNotBlank(field.getExamples())) {
            property.put("examples", List.of(exampleValue(field)));
        }
        properties.put(name, property);
        if (field.getRequired() != null && field.getRequired() == 1) {
            required.add(name);
        }
    }

    private static void appendResponseFields(StringBuilder builder, List<ResultField> fields, String prefix) {
        for (ResultField field : fields) {
            if (field == null) {
                continue;
            }
            String name = field.getFieldEn();
            if (StringUtils.isBlank(name)) {
                continue;
            }
            builder.append("\n- ").append(prefix).append(name).append("：")
                    .append(StringUtils.defaultString(field.getFieldName()))
                    .append("（").append(resultType(field)).append("）");
            String description = field.getDescription();
            if (StringUtils.isNotBlank(description)) {
                builder.append("，").append(description);
            }
            if (field.getChildren() != null) {
                appendResponseFields(builder, field.getChildren(), prefix + name + ".");
            }
        }
    }

    private static Object exampleValue(ParamField field) {
        if ("integer".equalsIgnoreCase(field.getValueType())) {
            try {
                return Long.parseLong(field.getExamples().trim());
            } catch (NumberFormatException ignored) {
                return field.getExamples();
            }
        }
        return field.getExamples();
    }

    private static String resultType(ResultField field) {
        String fieldType = StringUtils.trimToEmpty(field.getFieldType());
        if (!fieldType.isEmpty() && !"field".equals(fieldType)) {
            return fieldType;
        }
        return jsonType(field.getValueType());
    }

    private static String jsonType(String valueType) {
        Map<String, String> types = new LinkedHashMap<>();
        types.put("integer", "integer");
        types.put("number", "number");
        types.put("boolean", "boolean");
        types.put("array", "array");
        types.put("object", "object");
        return types.getOrDefault(StringUtils.defaultString(valueType), "string");
    }

}
