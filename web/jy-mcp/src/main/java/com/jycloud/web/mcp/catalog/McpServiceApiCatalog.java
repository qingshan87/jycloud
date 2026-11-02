package com.jycloud.web.mcp.catalog;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.jycloud.api.mcp.entity.json.ParamField;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import com.jycloud.api.mcp.entity.json.ResultField;
import com.jycloud.api.mcp.entity.json.UpstreamConfig;
import com.jycloud.api.mcp.vo.McpServiceOperationVO;
import com.jycloud.api.mcp.vo.McpToolDraftVO;
import com.jycloud.tool.common.exception.SysException;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 从内部服务 OpenAPI 文档读取接口，并转换成可人工修改的 MCP 工具草稿。
 */
@Slf4j
@Component
public class McpServiceApiCatalog {

    private static final Set<String> HTTP_METHODS =
            Set.of("get", "post", "put", "patch", "delete");
    private static final int MAX_SCHEMA_DEPTH = 5;

    private final RestClient internalClient;
    private final DiscoveryClient discoveryClient;

    public McpServiceApiCatalog(
            @Qualifier("mcpInternalRestClientBuilder") RestClient.Builder internalBuilder,
            DiscoveryClient discoveryClient) {
        this.internalClient = internalBuilder.build();
        this.discoveryClient = discoveryClient;
    }

    public List<McpServiceOperationVO> listOperations(String serviceName) {
        JSONObject document = loadDocument(serviceName);
        System.out.println(document.toJSONString());
        return parseOperations(serviceName, document);
    }

    public McpToolDraftVO buildDraft(String serviceName, String httpMethod, String path) {
        if (StringUtils.isAnyBlank(httpMethod, path)) {
            throw new SysException("接口方法和路径不能为空");
        }
        JSONObject document = loadDocument(serviceName);
        return buildDraftFromDocument(serviceName, httpMethod, path, document);
    }

    McpToolDraftVO buildDraftFromDocument(String serviceName, String httpMethod,
                                           String path, JSONObject document) {
        JSONObject pathItem = document.getJSONObject("paths") == null
                ? null : document.getJSONObject("paths").getJSONObject(path);
        JSONObject operation = pathItem == null ? null : pathItem.getJSONObject(httpMethod.toLowerCase(Locale.ROOT));
        if (operation == null) {
            throw new SysException("未找到所选接口：" + httpMethod.toUpperCase(Locale.ROOT) + " " + path);
        }
        List<String> warnings = new ArrayList<>();
        McpToolDraftVO draft = new McpToolDraftVO();
        draft.setToolCode(toolCode(serviceName, operation, httpMethod, path));
        draft.setToolName(firstText(operation.getString("summary"), operation.getString("operationId"),
                httpMethod.toUpperCase(Locale.ROOT) + " " + path));
        draft.setDescription(firstText(operation.getString("description"), operation.getString("summary"),
                "调用内部服务接口 " + httpMethod.toUpperCase(Locale.ROOT) + " " + path));
        draft.setTargetType(1);
        draft.setTargetService(serviceName);
        draft.setHttpMethod(httpMethod.toUpperCase(Locale.ROOT));
        draft.setUrlTemplate(path);
        draft.setAuthType(1);
        draft.setStatus(0);
        draft.setUpstreamConfig(new UpstreamConfig());

        JSONObject requestBody = resolve(document, operation.getJSONObject("requestBody"));
        String mediaType = selectRequestMediaType(requestBody);
        draft.setContentType("application/x-www-form-urlencoded".equals(mediaType) ? "FORM" : "JSON");

        List<ParamField> fields = parameterFields(document, pathItem, operation);
        appendRequestBodyFields(document, requestBody, mediaType, fields, warnings);
        draft.setParamFields(fields);
        draft.setResponseSpec(responseSpec(document, operation, warnings));
        draft.setWarnings(warnings);
        return draft;
    }

    JSONObject parseDocument(String text) {
        try {
            JSONObject document = JSON.parseObject(text);
            if (document == null || document.getJSONObject("paths") == null) {
                throw new IllegalArgumentException("缺少 paths");
            }
            return document;
        } catch (Exception e) {
            throw new SysException("服务 OpenAPI 文档格式不正确：" + e.getMessage());
        }
    }

    List<McpServiceOperationVO> parseOperations(String serviceName, JSONObject document) {
        List<McpServiceOperationVO> result = new ArrayList<>();
        JSONObject paths = document.getJSONObject("paths");
        if (paths == null) {
            return result;
        }
        for (Map.Entry<String, Object> pathEntry : paths.entrySet()) {
            if (!(pathEntry.getValue() instanceof JSONObject pathItem)) {
                continue;
            }
            for (String method : HTTP_METHODS) {
                JSONObject operation = pathItem.getJSONObject(method);
                if (operation == null) {
                    continue;
                }
                McpServiceOperationVO vo = new McpServiceOperationVO();
                vo.setServiceName(serviceName);
                vo.setHttpMethod(method.toUpperCase(Locale.ROOT));
                vo.setPath(pathEntry.getKey());
                vo.setOperationId(operation.getString("operationId"));
                vo.setSummary(operation.getString("summary"));
                vo.setDescription(operation.getString("description"));
                vo.setDeprecated(operation.getBooleanValue("deprecated"));
                JSONArray tags = operation.getJSONArray("tags");
                vo.setTags(tags == null ? List.of() : tags.toJavaList(String.class));
                result.add(vo);
            }
        }
        result.sort((left, right) -> {
            int byPath = left.getPath().compareTo(right.getPath());
            return byPath != 0 ? byPath : left.getHttpMethod().compareTo(right.getHttpMethod());
        });
        return result;
    }

    private JSONObject loadDocument(String serviceName) {
        String normalized = StringUtils.trimToNull(serviceName);
        if (normalized == null) {
            throw new SysException("内部服务名不能为空");
        }
        boolean registered;
        try {
            registered = discoveryClient.getServices().stream().anyMatch(normalized::equals);
        } catch (Exception e) {
            log.warn("【MCP导入】查询 Nacos 服务列表失败, service={}", normalized, e);
            throw new SysException("服务发现不可用，无法读取内部接口");
        }
        if (!registered) {
            throw new SysException("内部服务不存在或未注册：" + serviceName);
        }
        try {
            String document = internalClient.get()
                    .uri("http://" + normalized + "/v3/api-docs")
                    .retrieve()
                    .body(String.class);
            if (StringUtils.isBlank(document)) {
                throw new SysException("服务未返回 OpenAPI 文档");
            }
            return parseDocument(document);
        } catch (SysException e) {
            throw e;
        } catch (Exception e) {
            log.warn("【MCP导入】读取服务 OpenAPI 文档失败, service={}", normalized, e);
            throw new SysException("读取服务 OpenAPI 文档失败，请确认服务已暴露 /v3/api-docs");
        }
    }

    private List<ParamField> parameterFields(JSONObject document, JSONObject pathItem, JSONObject operation) {
        List<JSONObject> parameters = new ArrayList<>();
        appendParameters(document, pathItem.getJSONArray("parameters"), parameters);
        appendParameters(document, operation.getJSONArray("parameters"), parameters);

        Map<String, ParamField> unique = new LinkedHashMap<>();
        for (JSONObject parameter : parameters) {
            String name = StringUtils.trimToNull(parameter.getString("name"));
            String position = StringUtils.trimToNull(parameter.getString("in"));
            if (name == null || position == null) {
                continue;
            }
            JSONObject schema = resolve(document, parameter.getJSONObject("schema"));
            ParamField field = field(document, name, schema, position,
                    parameter.getBooleanValue("required"), 1,
                    parameter.getString("description"), parameter.getString("example"));
            unique.put(position + ":" + name, field);
        }
        return new ArrayList<>(unique.values());
    }

    private void appendParameters(JSONObject document, JSONArray source, List<JSONObject> target) {
        if (source == null) {
            return;
        }
        for (Object item : source) {
            if (item instanceof JSONObject object) {
                target.add(resolve(document, object));
            }
        }
    }

    private void appendRequestBodyFields(JSONObject document, JSONObject requestBody, String mediaType,
                                         List<ParamField> fields, List<String> warnings) {
        if (requestBody == null || mediaType == null) {
            return;
        }
        if ("multipart/form-data".equals(mediaType)) {
            warnings.add("该接口使用 multipart/form-data，当前 MCP 工具不支持文件上传，请人工调整入参");
            return;
        }
        JSONObject content = requestBody.getJSONObject("content");
        JSONObject media = content == null ? null : content.getJSONObject(mediaType);
        JSONObject schema = resolve(document, media == null ? null : media.getJSONObject("schema"));
        if (schema == null) {
            return;
        }
        Set<String> required = stringSet(schema.getJSONArray("required"));
        JSONObject properties = schema.getJSONObject("properties");
        if (properties == null) {
            warnings.add("请求体不是普通对象结构，未自动生成入参字段");
            return;
        }
        properties.forEach((name, value) -> {
            if (value instanceof JSONObject childSchema) {
                fields.add(field(document, name, childSchema, "body", required.contains(name), 1,
                        null, null));
            }
        });
    }

    private ParamField field(JSONObject document, String name, JSONObject source, String position,
                             boolean required, int depth, String description, String example) {
        JSONObject schema = flattenSchema(document, resolve(document, source), 0);
        ParamField field = new ParamField();
        field.setFieldEn(name);
        field.setFieldName(StringUtils.defaultIfBlank(schema == null ? null : schema.getString("title"), name));
        String fieldDescription = firstText(description,
                schema == null ? null : schema.getString("description"),
                schema == null ? null : schema.getString("title"),
                parameterDescription(name, position));
        field.setDescription(withSchemaDetails(fieldDescription, schema));
        field.setPosition(position);
        field.setRequired((byte) (required ? 1 : 0));

        if (depth > MAX_SCHEMA_DEPTH || schema == null) {
            field.setFieldType("field");
            field.setValueType("string");
            return field;
        }
        String type = schema.getString("type");
        if ("object".equals(type) || schema.getJSONObject("properties") != null) {
            field.setFieldType("map");
            field.setValueType("string");
            field.setChildren(objectFields(document, schema, position, depth + 1));
        } else if ("array".equals(type)) {
            field.setFieldType("table");
            field.setValueType("string");
            JSONObject items = resolve(document, schema.getJSONObject("items"));
            if (items != null && ("object".equals(items.getString("type")) || items.getJSONObject("properties") != null)) {
                field.setChildren(objectFields(document, items, position, depth + 1));
            }
        } else {
            field.setFieldType("field");
            field.setValueType("integer".equals(type) ? "integer" : "string");
        }

        if (schema.get("default") != null) {
            field.setDefaultValue(schema.get("default"));
        }
        if (schema.get("example") != null) {
            field.setExamples(String.valueOf(schema.get("example")));
        } else if (StringUtils.isNotBlank(example)) {
            field.setExamples(example);
        }
        return field;
    }

    private String parameterDescription(String name, String position) {
        String label = switch (StringUtils.defaultString(position)) {
            case "path" -> "路径参数";
            case "query" -> "查询参数";
            case "header" -> "请求头";
            case "body" -> "请求体字段";
            default -> "参数";
        };
        return label + "：" + name;
    }

    private String withSchemaDetails(String description, JSONObject schema) {
        if (schema == null) {
            return description;
        }
        String result = StringUtils.defaultString(description);
        String format = StringUtils.trimToNull(schema.getString("format"));
        if (format != null && !result.contains("格式：")) {
            result += "；格式：" + format;
        }
        JSONArray values = schema.getJSONArray("enum");
        if (values != null && !values.isEmpty() && !result.contains("可选值：")) {
            result += "；可选值：" + String.join("、", values.toJavaList(String.class));
        }
        return result;
    }

    private List<ParamField> objectFields(JSONObject document, JSONObject schema,
                                          String position, int depth) {
        JSONObject flattened = flattenSchema(document, schema, 0);
        JSONObject properties = flattened == null ? null : flattened.getJSONObject("properties");
        if (properties == null) {
            return List.of();
        }
        Set<String> required = stringSet(flattened.getJSONArray("required"));
        List<ParamField> result = new ArrayList<>();
        properties.forEach((name, value) -> {
            if (value instanceof JSONObject property) {
                result.add(field(document, name, property, position, required.contains(name), depth,
                        null, null));
            }
        });
        return result;
    }

    private ResponseSpec responseSpec(JSONObject document, JSONObject operation, List<String> warnings) {
        ResponseSpec spec = new ResponseSpec();
        JSONObject responses = operation.getJSONObject("responses");
        JSONObject response = responses == null ? null
                : responses.getJSONObject("200") != null ? responses.getJSONObject("200")
                : responses.getJSONObject("2XX");
        String mediaType = selectResponseMediaType(response);
        JSONObject schema = response == null || mediaType == null ? null
                : resolve(document, response.getJSONObject("content")
                .getJSONObject(mediaType).getJSONObject("schema"));
        schema = flattenSchema(document, schema, 0);
        if (schema == null) {
            return spec;
        }
        String responseDescription = response.getString("description");
        if (StringUtils.isNotBlank(responseDescription)
                && !"OK".equalsIgnoreCase(responseDescription)
                && !"成功".equals(responseDescription)) {
            spec.setNotes(responseDescription);
        }
        JSONObject properties = schema.getJSONObject("properties");
        if (properties != null && properties.containsKey("code") && properties.containsKey("data")) {
            spec.setSuccessField("code");
            spec.setSuccessValue(200);
            spec.setUnwrapPath("data");
            if (properties.containsKey("msg")) {
                spec.setMessageField("msg");
            } else if (properties.containsKey("message")) {
                spec.setMessageField("message");
            }
            JSONObject dataSchema = resolve(document, properties.getJSONObject("data"));
            spec.setFields(resultFields(document, dataSchema, 1));
            return spec;
        }
        spec.setFields(resultFields(document, schema, 1));
        warnings.add("未能识别统一响应包装，响应解析规则留空，接口结果将原样返回");
        return spec;
    }

    private List<ResultField> resultFields(JSONObject document, JSONObject source, int depth) {
        JSONObject schema = flattenSchema(document, resolve(document, source), 0);
        if (schema == null || depth > MAX_SCHEMA_DEPTH) {
            return List.of();
        }
        if ("array".equals(schema.getString("type"))) {
            return resultFields(document, schema.getJSONObject("items"), depth + 1);
        }
        JSONObject properties = schema.getJSONObject("properties");
        if (properties == null) {
            return List.of();
        }
        List<ResultField> result = new ArrayList<>();
        properties.forEach((name, value) -> {
            if (!(value instanceof JSONObject property)) {
                return;
            }
            JSONObject resolved = resolve(document, property);
            ResultField field = new ResultField();
            field.setFieldEn(name);
            field.setFieldName(StringUtils.defaultIfBlank(resolved == null ? null : resolved.getString("title"), name));
            field.setDescription(firstText(resolved == null ? null : resolved.getString("description"),
                    resolved == null ? null : resolved.getString("title"), name));
            String type = resolved == null ? "string" : resolved.getString("type");
            if ("object".equals(type)) {
                field.setFieldType("map");
            } else if ("array".equals(type)) {
                field.setFieldType("table");
            } else {
                field.setFieldType("field");
                field.setValueType("integer".equals(type) ? "integer" : type);
            }
            List<ResultField> children = resultFields(document, resolved, depth + 1);
            if (!children.isEmpty()) {
                field.setChildren(children);
            }
            result.add(field);
        });
        return result;
    }

    private JSONObject resolve(JSONObject document, JSONObject source) {
        if (source == null) {
            return null;
        }
        String reference = source.getString("$ref");
        if (StringUtils.isBlank(reference) || !reference.startsWith("#/")) {
            return source;
        }
        Object current = document;
        for (String segment : reference.substring(2).split("/")) {
            if (!(current instanceof JSONObject object)) {
                return null;
            }
            current = object.get(segment);
        }
        return current instanceof JSONObject object ? object : null;
    }

    /**
     * 合并 allOf 中的属性与必填项，便于把组合 Schema 映射成可编辑字段树。
     */
    private JSONObject flattenSchema(JSONObject document, JSONObject source, int depth) {
        JSONObject schema = resolve(document, source);
        if (schema == null || depth > MAX_SCHEMA_DEPTH || schema.getJSONArray("allOf") == null) {
            return schema;
        }
        JSONObject merged = new JSONObject();
        merged.putAll(schema);
        JSONObject properties = new JSONObject();
        JSONArray required = new JSONArray();
        addObjectProperties(properties, schema.getJSONObject("properties"));
        addStrings(required, schema.getJSONArray("required"));
        for (Object item : schema.getJSONArray("allOf")) {
            if (!(item instanceof JSONObject part)) {
                continue;
            }
            JSONObject flattened = flattenSchema(document, part, depth + 1);
            if (flattened == null) {
                continue;
            }
            addObjectProperties(properties, flattened.getJSONObject("properties"));
            addStrings(required, flattened.getJSONArray("required"));
        }
        merged.put("properties", properties);
        merged.put("required", required);
        return merged;
    }

    private void addObjectProperties(JSONObject target, JSONObject source) {
        if (source != null) {
            target.putAll(source);
        }
    }

    private void addStrings(JSONArray target, JSONArray source) {
        if (source == null) {
            return;
        }
        source.forEach(value -> {
            if (!target.contains(value)) {
                target.add(value);
            }
        });
    }

    private String selectRequestMediaType(JSONObject requestBody) {
        JSONObject content = requestBody == null ? null : requestBody.getJSONObject("content");
        if (content == null) {
            return null;
        }
        for (String type : List.of("application/json", "application/x-www-form-urlencoded", "multipart/form-data")) {
            if (content.containsKey(type)) {
                return type;
            }
        }
        return content.keySet().stream()
                .filter(type -> type.contains("json"))
                .findFirst()
                .orElse(content.keySet().stream().findFirst().orElse(null));
    }

    private String selectResponseMediaType(JSONObject response) {
        JSONObject content = response == null ? null : response.getJSONObject("content");
        if (content == null) {
            return null;
        }
        if (content.containsKey("application/json")) {
            return "application/json";
        }
        String jsonLike = content.keySet().stream()
                .filter(type -> type.contains("json"))
                .findFirst()
                .orElse(null);
        if (jsonLike != null) {
            return jsonLike;
        }
        // Springdoc 在未显式声明 produces 时通常返回 */*，Schema 仍然是 JSON 结构。
        return content.containsKey("*/*") ? "*/*" : null;
    }

    private Set<String> stringSet(JSONArray array) {
        return array == null ? Set.of() : new LinkedHashSet<>(array.toJavaList(String.class));
    }

    private String toolCode(String serviceName, JSONObject operation, String method, String path) {
        String service = snake(serviceName);
        String operationId = StringUtils.trimToNull(operation.getString("operationId"));
        String operationPart;
        if (operationId != null && operationId.contains("_")) {
            String[] parts = operationId.split("_", 2);
            operationPart = parts[0].endsWith("Controller") ? parts[1] : operationId;
        } else if (operationId != null) {
            operationPart = operationId;
        } else {
            operationPart = method + "_" + path;
        }
        String normalized = (service + "_" + snake(operationPart))
                .replaceAll("_+", "_")
                .replaceAll("^_+|_+$", "");
        if (!normalized.matches("^[a-z].*")) {
            normalized = "tool_" + normalized;
        }
        if (normalized.length() > 64) {
            normalized = normalized.substring(0, 64);
        }
        return normalized.replaceAll("_+$", "");
    }

    private String snake(String value) {
        return StringUtils.defaultString(value)
                .replaceAll("([a-z0-9])([A-Z])", "$1_$2")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_+|_+$", "");
    }

    private String firstText(String... values) {
        for (String value : values) {
            if (StringUtils.isNotBlank(value)) {
                return value.trim();
            }
        }
        return "";
    }
}
