package com.jycloud.service.agent.support;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.apache.commons.lang3.StringUtils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * 工具调用参数和结果摘要工具。
 */
public final class AgentToolCallSummarySupport {

    private static final int MAX_DEPTH = 4;
    private static final int MAX_LIST_SIZE = 20;
    private static final int MAX_TEXT_LENGTH = 120;
    private static final int MAX_RESULT_LENGTH = 1800;
    private static final Set<String> SENSITIVE_KEYWORDS = Set.of(
            "password",
            "passwd",
            "token",
            "secret",
            "authorization",
            "credential",
            "cipher",
            "cookie",
            "apikey",
            "api_key",
            "phone",
            "mobile",
            "email",
            "idcard",
            "id_card");

    private AgentToolCallSummarySupport() {
    }

    /**
     * 生成脱敏参数 JSON 摘要。
     *
     * @param rawArguments 模型生成的原始参数
     * @return 可写入审计表的摘要
     */
    public static String summarizeArguments(String rawArguments) {
        if (StringUtils.isBlank(rawArguments)) {
            return null;
        }
        try {
            Object parsed = JSON.parse(rawArguments);
            return JSON.toJSONString(sanitize(parsed, null, 0));
        } catch (Exception e) {
            return JSON.toJSONString(Map.of(
                    "parseable", false,
                    "argumentLength", rawArguments.length()));
        }
    }

    /**
     * 生成有长度上限的工具结果摘要。
     *
     * @param rawResult 原始工具结果
     * @return 截断后的结果摘要
     */
    public static String summarizeResult(String rawResult) {
        String result = StringUtils.trimToNull(rawResult);
        if (result == null) {
            return null;
        }
        if (result.length() <= MAX_RESULT_LENGTH) {
            return result;
        }
        return result.substring(0, MAX_RESULT_LENGTH)
                + "...(truncated,total=" + result.length() + ")";
    }

    /**
     * 计算原始参数的 SHA-256。
     *
     * @param rawArguments 原始参数
     * @return 十六进制哈希；空参数返回 null
     */
    public static String sha256(String rawArguments) {
        if (rawArguments == null) {
            return null;
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(rawArguments.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder(digest.length * 2);
            for (byte value : digest) {
                result.append(String.format("%02x", value));
            }
            return result.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private static Object sanitize(Object value, String fieldName, int depth) {
        if (value == null) {
            return null;
        }
        if (depth > MAX_DEPTH) {
            return "[MAX_DEPTH]";
        }
        if (value instanceof JSONObject object) {
            Map<String, Object> result = new LinkedHashMap<>();
            object.forEach((key, child) -> result.put(
                    key, sanitize(child, key, depth + 1)));
            return result;
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> result = new LinkedHashMap<>();
            map.forEach((key, child) -> {
                String childKey = String.valueOf(key);
                result.put(childKey, sanitize(child, childKey, depth + 1));
            });
            return result;
        }
        if (value instanceof JSONArray array) {
            return sanitizeList(array, fieldName, depth);
        }
        if (value instanceof List<?> list) {
            return sanitizeList(list, fieldName, depth);
        }
        if (isSensitive(fieldName)) {
            return "[REDACTED]";
        }
        if (value instanceof String text) {
            return StringUtils.abbreviate(text, MAX_TEXT_LENGTH);
        }
        return value;
    }

    private static List<Object> sanitizeList(Iterable<?> values, String fieldName, int depth) {
        List<Object> result = new ArrayList<>();
        int index = 0;
        for (Object value : values) {
            if (index++ >= MAX_LIST_SIZE) {
                result.add("[TRUNCATED]");
                break;
            }
            result.add(sanitize(value, fieldName, depth + 1));
        }
        return result;
    }

    private static boolean isSensitive(String fieldName) {
        if (StringUtils.isBlank(fieldName)) {
            return false;
        }
        String normalized = fieldName.toLowerCase(Locale.ROOT).replace("-", "");
        return SENSITIVE_KEYWORDS.stream().anyMatch(normalized::contains);
    }
}
