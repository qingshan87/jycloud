package com.jycloud.service.mcp.support;

import com.jycloud.api.mcp.dto.McpToolSaveDTO;
import com.jycloud.api.mcp.entity.json.OutputRule;
import com.jycloud.api.mcp.entity.json.ParamField;
import com.jycloud.api.mcp.entity.json.ResponseSpec;
import com.jycloud.api.mcp.entity.json.UpstreamConfig;
import com.jycloud.tool.common.exception.SysException;
import org.apache.commons.lang3.StringUtils;

import java.net.URI;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * MCP 工具配置的基础合法性校验。
 */
public final class McpToolValidator {

    private static final Pattern TOOL_CODE = Pattern.compile("^[a-z][a-z0-9_]{1,63}$");
    private static final Set<String> HTTP_METHODS = Set.of("GET", "POST", "PUT", "PATCH", "DELETE");
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{([^{}/]+)}");
    private static final Set<String> FIELD_TYPES = Set.of("field", "map", "table");
    private static final Set<String> VALUE_TYPES = Set.of("string", "integer");
    private static final Set<String> POSITIONS = Set.of("path", "query", "body", "header");
    private static final Set<String> OUTPUT_ACTIONS = Set.of("keep", "exclude", "mask");
    private static final int MAX_FIELDS = 50;
    private static final int MAX_DEPTH = 3;
    private static final byte DEFAULT_STATUS = 1;

    private McpToolValidator() {
    }

    public static void validate(McpToolSaveDTO dto) {
        if (dto == null) {
            throw new SysException("工具配置不能为空");
        }
        dto.setToolCode(StringUtils.trim(dto.getToolCode()));
        dto.setToolName(StringUtils.trim(dto.getToolName()));
        dto.setDescription(StringUtils.trim(dto.getDescription()));
        dto.setClientId(StringUtils.trim(dto.getClientId()));
        dto.setTargetService(StringUtils.trim(dto.getTargetService()));
        dto.setBaseUrl(StringUtils.trim(dto.getBaseUrl()));
        dto.setUrlTemplate(StringUtils.trim(dto.getUrlTemplate()));

        if (!TOOL_CODE.matcher(StringUtils.defaultString(dto.getToolCode())).matches()) {
            throw new SysException("toolCode 必须是小写 snake_case，长度 2-64");
        }
        requireText(dto.getToolName(), "toolName");
        requireText(dto.getDescription(), "description");
        requireText(dto.getClientId(), "clientId");
        requireText(dto.getUrlTemplate(), "urlTemplate");

        String method = StringUtils.upperCase(StringUtils.trim(dto.getHttpMethod()));
        if (!HTTP_METHODS.contains(method)) {
            throw new SysException("httpMethod 仅支持 GET/POST/PUT/PATCH/DELETE");
        }
        dto.setHttpMethod(method);

        byte targetType = dto.getTargetType() == null ? 1 : dto.getTargetType();
        if (targetType != 1 && targetType != 2) {
            throw new SysException("targetType 仅支持 1=内部服务、2=外部API");
        }
        dto.setTargetType(targetType);
        if (targetType == 1) {
            requireText(dto.getTargetService(), "targetService");
            dto.setBaseUrl("");
        } else {
            requireText(dto.getBaseUrl(), "baseUrl");
            validateHttpsOrDefault(dto.getBaseUrl());
            dto.setTargetService("");
        }

        byte authType = dto.getAuthType() == null ? 1 : dto.getAuthType();
        if (authType < 0 || authType > 2) {
            throw new SysException("authType 仅支持 0=无、1=透传JWT、2=静态请求头");
        }
        dto.setAuthType(authType);
        dto.setStatus(dto.getStatus() == null ? DEFAULT_STATUS : dto.getStatus());
        if (dto.getStatus() != 0 && dto.getStatus() != 1) {
            throw new SysException("status 仅支持 1=启用、0=停用");
        }

        dto.setContentType(normalizeContentType(dto.getContentType()));
        validateParamFields(dto);
        validateUpstreamConfig(dto.getUpstreamConfig());
        validateResponseSpec(dto.getResponseSpec());
    }

    private static void requireText(String value, String field) {
        if (StringUtils.isBlank(value)) {
            throw new SysException(field + " 不能为空");
        }
    }

    private static void validateHttpsOrDefault(String baseUrl) {
        try {
            URI uri = URI.create(baseUrl);
            if ((!"https".equalsIgnoreCase(uri.getScheme()) && !"http".equalsIgnoreCase(uri.getScheme()))
                    || StringUtils.isBlank(uri.getHost())) {
                throw new IllegalArgumentException();
            }
        } catch (Exception e) {
            throw new SysException("baseUrl 必须是合法的 HTTP/HTTPS 地址");
        }
    }

    private static String normalizeContentType(String contentType) {
        String normalized = StringUtils.upperCase(StringUtils.trimToNull(contentType));
        if (normalized == null) {
            return null;
        }
        if (!"JSON".equals(normalized) && !"FORM".equals(normalized)) {
            throw new SysException("contentType 仅支持 JSON 或 FORM");
        }
        return normalized;
    }

    private static void validateParamFields(McpToolSaveDTO dto) {
        List<ParamField> fields = dto.getParamFields();
        if (fields == null || fields.isEmpty()) {
            validatePathPlaceholders(dto.getUrlTemplate(), Set.of());
            return;
        }
        Set<String> topLevelNames = new LinkedHashSet<>();
        int[] count = {0};
        validateFields(fields, 1, topLevelNames, count);
        Set<String> pathFields = new LinkedHashSet<>();
        for (ParamField field : fields) {
            if (field != null && ("path".equalsIgnoreCase(field.getPosition()) || field.getPosition() == null)) {
                pathFields.add(field.getFieldEn());
            }
        }
        validatePathPlaceholders(dto.getUrlTemplate(), pathFields);
    }

    private static void validateFields(List<ParamField> fields, int depth,
                                       Set<String> names, int[] count) {
        if (depth > MAX_DEPTH) {
            throw new SysException("paramFields 嵌套层级不能超过 " + MAX_DEPTH);
        }
        for (ParamField field : fields) {
            if (field == null) {
                continue;
            }
            if (++count[0] > MAX_FIELDS) {
                throw new SysException("paramFields 字段数量不能超过 " + MAX_FIELDS);
            }
            String name = StringUtils.trimToNull(field.getFieldEn());
            if (name == null) {
                throw new SysException("paramFields 存在未填写 fieldEn 的字段");
            }
            field.setFieldEn(name);
            if (!names.add(name)) {
                throw new SysException("paramFields 同层字段名重复：" + name);
            }
            String type = StringUtils.defaultIfBlank(field.getFieldType(), "field").toLowerCase();
            if (!FIELD_TYPES.contains(type)) {
                throw new SysException("字段 " + name + " 的 fieldType 仅支持 field/map/table");
            }
            field.setFieldType(type);
            if ("field".equals(type)) {
                String valueType = StringUtils.defaultIfBlank(field.getValueType(), "string").toLowerCase();
                if (!VALUE_TYPES.contains(valueType)) {
                    throw new SysException("字段 " + name + " 的 valueType 仅支持 string/integer");
                }
                field.setValueType(valueType);
            }
            byte required = field.getRequired() == null ? 0 : field.getRequired();
            if (required != 0 && required != 1) {
                throw new SysException("字段 " + name + " 的 required 仅支持 0 或 1");
            }
            field.setRequired(required);
            String position = StringUtils.trimToNull(field.getPosition());
            if (position != null && !POSITIONS.contains(position.toLowerCase())) {
                throw new SysException("字段 " + name + " 的 position 仅支持 path/query/body/header");
            }
            if (position != null) {
                field.setPosition(position.toLowerCase());
            }
            List<ParamField> children = field.getChildren();
            if ("map".equals(type) && (children == null || children.isEmpty())) {
                throw new SysException("字段 " + name + " 是 map，必须配置 children");
            }
            if ("field".equals(type) && children != null && !children.isEmpty()) {
                throw new SysException("字段 " + name + " 是标量，不应配置 children");
            }
            if (children != null && !children.isEmpty()) {
                validateFields(children, depth + 1, new LinkedHashSet<>(), count);
            }
        }
    }

    private static void validatePathPlaceholders(String urlTemplate, Set<String> pathFields) {
        Matcher matcher = PLACEHOLDER.matcher(StringUtils.defaultString(urlTemplate));
        while (matcher.find()) {
            if (!pathFields.contains(matcher.group(1))) {
                throw new SysException("URL 模板占位符 {" + matcher.group(1) + "} 未配置对应入参字段");
            }
        }
    }

    private static void validateUpstreamConfig(UpstreamConfig config) {
        if (config == null) {
            return;
        }
        if (config.getTimeoutMs() != null && config.getTimeoutMs() <= 0) {
            throw new SysException("upstreamConfig.timeoutMs 必须大于 0");
        }
        if (config.getRetry() != null && (config.getRetry() < 0 || config.getRetry() > 2)) {
            throw new SysException("upstreamConfig.retry 仅支持 0~2");
        }
        if (Boolean.FALSE.equals(config.getVerifySsl())) {
            throw new SysException("当前版本不支持跳过上游 SSL 证书校验");
        }
    }

    private static void validateResponseSpec(ResponseSpec responseSpec) {
        if (responseSpec == null || responseSpec.getOutputRules() == null) {
            return;
        }
        for (OutputRule rule : responseSpec.getOutputRules()) {
            if (rule == null) {
                continue;
            }
            String action = StringUtils.lowerCase(StringUtils.trim(rule.getAction()));
            if (!OUTPUT_ACTIONS.contains(action)) {
                throw new SysException("responseSpec.outputRules.action 仅支持 keep/exclude/mask");
            }
            if (StringUtils.isBlank(rule.getPath())) {
                throw new SysException("responseSpec.outputRules.path 不能为空");
            }
            rule.setAction(action);
            rule.setPath(StringUtils.trim(rule.getPath()));
        }
    }
}
