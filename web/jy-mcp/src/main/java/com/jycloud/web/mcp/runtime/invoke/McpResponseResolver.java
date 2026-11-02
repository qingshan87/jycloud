package com.jycloud.web.mcp.runtime.invoke;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import org.apache.commons.lang3.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 上游响应解析。完整响应不返回给模型之外，也不进入审计正文。
 */
public final class McpResponseResolver {

    private static final int MAX_RESPONSE_BYTES = 4 * 1024 * 1024;

    private McpResponseResolver() {
    }

    public static String resolve(McpTool tool, McpUpstreamResponse response) {
        if (response.status() < 200 || response.status() >= 300) {
            throw new McpToolCallException("上游接口返回 HTTP " + response.status());
        }
        if (response.body() == null || response.body().length == 0) {
            return "";
        }
        if (response.body().length > MAX_RESPONSE_BYTES) {
            throw new McpToolCallException("上游响应超过 4MB，当前工具不支持该响应");
        }
        String contentType = StringUtils.defaultString(response.contentType());
        if (contentType.startsWith("image/") || contentType.startsWith("audio/")
                || contentType.startsWith("video/") || contentType.contains("octet-stream")) {
            throw new McpToolCallException("当前工具不直接返回二进制文件，请调用业务导出接口");
        }

        String text = new String(response.body(), StandardCharsets.UTF_8);
        ResponseSpec spec = tool.getResponseSpec();
        if (spec == null || !hasResolveRule(spec)) {
            return text;
        }

        JSONObject json;
        try {
            json = JSON.parseObject(text);
        } catch (Exception e) {
            return text;
        }
        if (json == null) {
            return text;
        }

        checkSuccess(spec, json);
        Object result = json;
        String unwrapPath = spec.getUnwrapPath();
        if (StringUtils.isNotBlank(unwrapPath)) {
            result = readPath(json, unwrapPath);
            if (result == null) {
                throw new McpToolCallException("上游响应中不存在解包路径：" + unwrapPath);
            }
        }
        result = applyKeepFields(result, spec.getKeepFields());
        return result instanceof String textResult ? textResult : JSON.toJSONString(result);
    }

    private static boolean hasResolveRule(ResponseSpec spec) {
        return spec.getSuccessField() != null || spec.getSuccessValue() != null
                || spec.getCodeField() != null || spec.getUnwrapPath() != null
                || spec.getMessageField() != null || spec.getKeepFields() != null;
    }

    private static void checkSuccess(ResponseSpec spec, JSONObject json) {
        String successField = spec.getSuccessField();
        Object successValue = spec.getSuccessValue();
        if (StringUtils.isBlank(successField) || successValue == null) {
            return;
        }
        Object actual = readPath(json, successField);
        if (!String.valueOf(successValue).equals(String.valueOf(actual))) {
            String messageField = spec.getMessageField();
            Object message = StringUtils.isBlank(messageField) ? null : readPath(json, messageField);
            throw new McpToolCallException(StringUtils.defaultIfBlank(
                    message == null ? null : String.valueOf(message), "上游业务处理失败"));
        }
    }

    private static Object readPath(Object root, String path) {
        Object current = root;
        for (String segment : StringUtils.split(path, '.')) {
            if (current instanceof JSONObject object) {
                current = object.get(segment);
            } else if (current instanceof java.util.Map<?, ?> map) {
                current = map.get(segment);
            } else {
                return null;
            }
        }
        return current;
    }

    private static Object applyKeepFields(Object value, List<String> keepFields) {
        if (keepFields == null || keepFields.isEmpty() || !(value instanceof JSONObject object)) {
            return value;
        }
        Set<String> rootFields = new LinkedHashSet<>();
        for (Object item : keepFields) {
            String path = String.valueOf(item);
            rootFields.add(StringUtils.substringBefore(path, ".").replace("[]", ""));
        }
        JSONObject filtered = new JSONObject();
        rootFields.forEach(field -> {
            if (object.containsKey(field)) {
                filtered.put(field, object.get(field));
            }
        });
        return filtered;
    }

}
