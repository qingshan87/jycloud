package com.jycloud.web.mcp.runtime.invoke;

import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.api.mcp.entity.json.ParamField;
import org.apache.commons.lang3.StringUtils;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 将模型参数转换为上游 HTTP 请求。
 */
public final class McpRequestBuilder {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^{}/]+)}");

    private McpRequestBuilder() {
    }

    public static McpUpstreamRequest build(McpTool tool, Map<String, Object> arguments) {
        Map<String, Object> args = arguments == null ? Map.of() : arguments;
        String path = StringUtils.defaultString(tool.getUrlTemplate());
        String method = StringUtils.upperCase(StringUtils.trimToEmpty(tool.getHttpMethod()));
        boolean form = "FORM".equalsIgnoreCase(StringUtils.trimToEmpty(tool.getContentType()));
        Set<String> placeholders = placeholdersOf(path);

        Map<String, String> query = new LinkedHashMap<>();
        Map<String, String> headers = new LinkedHashMap<>();
        Map<String, Object> body = new LinkedHashMap<>();
        Map<String, String> formBody = new LinkedHashMap<>();

        for (ParamField field : fields(tool)) {
            String name = StringUtils.trimToNull(field.getFieldEn());
            if (name == null) {
                continue;
            }
            Object value = args.containsKey(name) ? args.get(name) : field.getDefaultValue();
            if (value == null) {
                if (field.getRequired() != null && field.getRequired() == 1) {
                    throw new McpToolCallException("缺少必填参数：" + name);
                }
                continue;
            }
            value = normalize(field, name, value);
            String position = positionOf(field, name, placeholders, method);
            switch (position) {
                case "path" -> path = path.replace("{" + name + "}", encode(String.valueOf(value)));
                case "query" -> query.put(name, encode(queryValue(value)));
                case "header" -> headers.put(name, String.valueOf(value));
                default -> {
                    if (form) {
                        if (!"field".equals(StringUtils.defaultIfBlank(field.getFieldType(), "field"))) {
                            throw new McpToolCallException("FORM 请求的 body 参数只允许标量：" + name);
                        }
                        formBody.put(name, String.valueOf(value));
                    } else {
                        body.put(name, value);
                    }
                }
            }
        }

        Matcher unmatched = PLACEHOLDER.matcher(path);
        if (unmatched.find()) {
            throw new McpToolCallException("URL 模板占位符未替换：" + unmatched.group());
        }
        if (form) {
            return new McpUpstreamRequest(path, query, headers, null, formBody.isEmpty() ? null : formBody);
        }
        return new McpUpstreamRequest(path, query, headers, body.isEmpty() ? null : body, null);
    }

    private static List<ParamField> fields(McpTool tool) {
        if (tool.getParamFields() == null || tool.getParamFields().isEmpty()) {
            return List.of();
        }
        return tool.getParamFields();
    }

    private static String positionOf(ParamField field, String name, Set<String> placeholders, String method) {
        String position = StringUtils.trimToNull(field.getPosition());
        if (position != null) {
            return position.toLowerCase();
        }
        if (placeholders.contains(name)) {
            return "path";
        }
        return ("GET".equals(method) || "DELETE".equals(method)) ? "query" : "body";
    }

    private static Object normalize(ParamField field, String name, Object value) {
        if (!"integer".equalsIgnoreCase(field.getValueType())) {
            return value;
        }
        if (value instanceof Number) {
            return value;
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException e) {
            throw new McpToolCallException("参数 " + name + " 必须是整数");
        }
    }

    private static String queryValue(Object value) {
        if (value instanceof Iterable<?> iterable) {
            List<String> values = new ArrayList<>();
            iterable.forEach(item -> values.add(String.valueOf(item)));
            return String.join(",", values);
        }
        return String.valueOf(value);
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static Set<String> placeholdersOf(String template) {
        Set<String> result = new java.util.LinkedHashSet<>();
        Matcher matcher = PLACEHOLDER.matcher(StringUtils.defaultString(template));
        while (matcher.find()) {
            result.add(matcher.group(1));
        }
        return result;
    }
}
