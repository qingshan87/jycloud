package com.jycloud.api.user.handler;

import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.ReflectionUtils;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 根据用户 ID 为实体回填完整用户对象。
 */
@Slf4j
@RequiredArgsConstructor
public class TableUserService {

    private static final Map<String, String> DEFAULT_USER_FIELD_MAP = Map.of(
            "createUid", "createUser",
            "updateUid", "updateUser");

    private final IUserClient userClient;

    public <T> void handleUser(T data) throws Exception {
        handleUser(data, DEFAULT_USER_FIELD_MAP);
    }

    public <T> void handleUser(T data, Map<String, String> userFieldMap) throws Exception {
        if (data == null) {
            return;
        }
        handleUser(List.of(data), userFieldMap);
    }

    public <T> void handleUser(List<T> dataList) throws Exception {
        handleUser(dataList, DEFAULT_USER_FIELD_MAP);
    }

    public <T> void handleUser(List<T> dataList, Map<String, String> userFieldMap) throws Exception {
        if (dataList == null || dataList.isEmpty()
                || userFieldMap == null || userFieldMap.isEmpty()) {
            return;
        }

        List<String> userIds = collectUserIds(dataList, userFieldMap);
        if (userIds.isEmpty()) {
            return;
        }

        ServerResponse<List<UserVO>> response = userClient.getUsersByIds(userIds);
        if (!ServerResponse.isSuccess(response) || response.getData() == null) {
            String message = response == null ? "查询用户失败" : response.getMsg();
            throw new SysException("批量查询用户失败: " + StringUtils.defaultIfBlank(message, "未知错误"));
        }

        Map<String, UserVO> userMap = response.getData().stream()
                .filter(user -> user != null && user.getUserId() != null)
                .collect(Collectors.toMap(
                        user -> String.valueOf(user.getUserId()),
                        Function.identity(),
                        (left, right) -> left));
        if (userMap.isEmpty()) {
            return;
        }

        for (T data : dataList) {
            if (data == null) {
                continue;
            }
            for (Map.Entry<String, String> fieldEntry : userFieldMap.entrySet()) {
                String userId = getUserId(data, fieldEntry.getKey());
                if (StringUtils.isBlank(userId)) {
                    continue;
                }
                UserVO user = userMap.get(userId);
                if (user != null) {
                    setUser(data, fieldEntry.getValue(), user);
                }
            }
        }
    }

    private <T> List<String> collectUserIds(List<T> dataList, Map<String, String> fieldMap) {
        Set<String> userIds = new LinkedHashSet<>();
        for (T data : dataList) {
            if (data == null) {
                continue;
            }
            for (String sourceField : fieldMap.keySet().stream().sorted().toList()) {
                String userId = getUserId(data, sourceField);
                if (StringUtils.isNotBlank(userId) && !"0".equals(userId)) {
                    userIds.add(userId);
                }
            }
        }
        return new ArrayList<>(userIds);
    }

    private String getUserId(Object data, String fieldName) {
        Field field = ReflectionUtils.findField(data.getClass(), fieldName);
        if (field == null) {
            log.warn("用户 ID 字段 {} 不存在，类: {}", fieldName, data.getClass().getName());
            return null;
        }
        ReflectionUtils.makeAccessible(field);
        Object value = ReflectionUtils.getField(field, data);
        return value == null ? null : String.valueOf(value).trim();
    }

    private void setUser(Object data, String fieldName, UserVO user) {
        Field field = ReflectionUtils.findField(data.getClass(), fieldName);
        if (field == null) {
            log.warn("用户展示字段 {} 不存在，类: {}", fieldName, data.getClass().getName());
            return;
        }
        ReflectionUtils.makeAccessible(field);
        try {
            ReflectionUtils.setField(field, data, user);
        } catch (IllegalArgumentException e) {
            log.warn("用户展示字段 {} 类型不是 UserVO，类: {}", fieldName, data.getClass().getName());
        }
    }
}
