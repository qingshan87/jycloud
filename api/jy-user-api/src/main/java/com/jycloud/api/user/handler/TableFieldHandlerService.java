package com.jycloud.api.user.handler;

import com.jycloud.api.user.constant.TableColumnEnum;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.tool.common.context.UserContext;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 将实体中的 ID 字段翻译为表格展示字段。
 *
 * <p>默认处理 {@code createUid -> createUserName} 与
 * {@code updateUid -> updateUserName}。具体数据由 {@link TableColumnDataHandler}
 * 扩展，API 模块不直接访问用户中心数据库。</p>
 */
@Slf4j
public class TableFieldHandlerService {

    private static final Map<String, String> DEFAULT_USER_FIELD_MAP = Map.of(
            "createUid", "createUserName",
            "updateUid", "updateUserName");

    private static final Map<String, Map<String, String>> DEFAULT_FIELD_MAPS = Map.of(
            TableColumnEnum.USER.getCode(), DEFAULT_USER_FIELD_MAP,
            TableColumnEnum.TENANT.getCode(), Map.of("tenantId", "tenantName"),
            TableColumnEnum.DEPT.getCode(), Map.of("deptId", "deptName"),
            TableColumnEnum.CLIENT.getCode(), Map.of("clientId", "clientName"),
            TableColumnEnum.PROJECT.getCode(), Map.of("projectId", "projectName"));

    private final Map<String, TableColumnDataHandler> handlerMap;

    public TableFieldHandlerService(List<TableColumnDataHandler> handlers) {
        this.handlerMap = handlers == null ? Map.of() : handlers.stream()
                .filter(handler -> handler != null && StringUtils.isNotBlank(handler.column()))
                .collect(Collectors.toUnmodifiableMap(
                        TableColumnDataHandler::column,
                        Function.identity(),
                        (left, right) -> {
                            log.warn("表格字段处理器 {} 重复，保留后注册的实现", left.column());
                            return right;
                        }));
    }

    public <T> void handleData(T data) throws Exception {
        handleData(data, getTableFieldMaps());
    }

    public <T> void handleData(T data, String... columns) throws Exception {
        handleData(data, getTableFieldMaps(columns));
    }

    public <T> void handleData(T data, TableFieldMapDto... mappings) throws Exception {
        handleData(data, Arrays.asList(mappings));
    }

    public <T> void handleData(T data, List<TableFieldMapDto> mappings) throws Exception {
        if (data == null) {
            return;
        }
        handleData(List.of(data), mappings);
    }

    public <T> void handleData(List<T> dataList) throws Exception {
        handleData(dataList, getTableFieldMaps());
    }

    public <T> void handleData(List<T> dataList, String... columns) throws Exception {
        handleData(dataList, getTableFieldMaps(columns));
    }

    public <T> void handleData(List<T> dataList, TableFieldMapDto... mappings) throws Exception {
        handleData(dataList, Arrays.asList(mappings));
    }

    public <T> void handleData(List<T> dataList, List<TableFieldMapDto> mappings) throws Exception {
        if (dataList == null || dataList.isEmpty() || mappings == null || mappings.isEmpty()) {
            return;
        }

        String tenantId = UserContext.getTenantId();
        for (TableFieldMapDto mapping : mappings) {
            if (mapping == null || mapping.getFieldMap() == null || mapping.getFieldMap().isEmpty()) {
                continue;
            }
            collectFieldIds(dataList, mapping);
            if (mapping.getFieldIds().isEmpty()) {
                continue;
            }
            TableColumnDataHandler handler = handlerMap.get(mapping.getColumn());
            if (handler == null) {
                log.warn("未找到表格字段处理器: {}", mapping.getColumn());
                continue;
            }
            handler.dataHandler(mapping, tenantId);
        }

        applyMappings(dataList, mappings);
    }

    private List<TableFieldMapDto> getTableFieldMaps(String... columns) {
        String[] selectedColumns = columns == null || columns.length == 0
                ? new String[]{TableColumnEnum.USER.getCode()} : columns;
        List<TableFieldMapDto> result = new ArrayList<>();
        for (String column : selectedColumns) {
            String normalizedColumn = StringUtils.lowerCase(StringUtils.trim(column));
            Map<String, String> fieldMap = DEFAULT_FIELD_MAPS.get(normalizedColumn);
            if (fieldMap == null) {
                continue;
            }
            TableFieldMapDto mapping = new TableFieldMapDto();
            mapping.setColumn(normalizedColumn);
            mapping.setFieldMap(new HashMap<>(fieldMap));
            result.add(mapping);
        }
        return result;
    }

    private <T> void collectFieldIds(List<T> dataList, TableFieldMapDto mapping) {
        Set<String> ids = new LinkedHashSet<>();
        for (T data : dataList) {
            if (data == null) {
                continue;
            }
            for (String sourceField : mapping.getFieldMap().keySet().stream().sorted().toList()) {
                Object value = getFieldValue(data, sourceField);
                String id = value == null ? null : String.valueOf(value).trim();
                if (StringUtils.isNotBlank(id) && !"0".equals(id)) {
                    ids.add(id);
                }
            }
        }
        mapping.setFieldIds(new ArrayList<>(ids));
        mapping.setDataMap(new HashMap<>());
    }

    private <T> void applyMappings(List<T> dataList, List<TableFieldMapDto> mappings) {
        for (T data : dataList) {
            if (data == null) {
                continue;
            }
            for (TableFieldMapDto mapping : mappings) {
                if (mapping == null || mapping.getDataMap() == null || mapping.getDataMap().isEmpty()) {
                    continue;
                }
                for (Map.Entry<String, String> fieldEntry : mapping.getFieldMap().entrySet()) {
                    Object idValue = getFieldValue(data, fieldEntry.getKey());
                    if (idValue == null) {
                        continue;
                    }
                    Object displayValue = mapping.getDataMap().get(String.valueOf(idValue));
                    if (displayValue == null) {
                        continue;
                    }
                    setFieldValue(data, fieldEntry.getValue(), displayValue);
                }
            }
        }
    }

    private Object getFieldValue(Object data, String fieldName) {
        Field field = ReflectionUtils.findField(data.getClass(), fieldName);
        if (field == null) {
            log.warn("表格字段 {} 不存在，类: {}", fieldName, data.getClass().getName());
            return null;
        }
        ReflectionUtils.makeAccessible(field);
        return ReflectionUtils.getField(field, data);
    }

    private void setFieldValue(Object data, String fieldName, Object value) {
        Field field = ReflectionUtils.findField(data.getClass(), fieldName);
        if (field == null) {
            log.warn("表格展示字段 {} 不存在，类: {}", fieldName, data.getClass().getName());
            return;
        }
        ReflectionUtils.makeAccessible(field);
        try {
            ReflectionUtils.setField(field, data, value);
        } catch (IllegalArgumentException e) {
            log.warn("表格展示字段 {} 类型不匹配，值类型: {}", fieldName, value.getClass().getName());
        }
    }
}
