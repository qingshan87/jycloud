package com.jycloud.api.user.handler.impl;

import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.constant.TableColumnEnum;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.api.user.handler.TableColumnDataHandler;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.tool.common.api.ServerResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户 ID 到用户展示名称的处理器。
 */
@Slf4j
@RequiredArgsConstructor
public class UserNameHandlerImpl implements TableColumnDataHandler {

    private final IUserClient userClient;

    @Override
    public void dataHandler(TableFieldMapDto tableFieldMap, String tenantId) {
        Map<String, Object> dataMap = new HashMap<>();
        try {
            ServerResponse<List<UserVO>> response =
                    userClient.getUsersByIds(tableFieldMap.getFieldIds());
            if (ServerResponse.isSuccess(response) && response.getData() != null) {
                for (UserVO user : response.getData()) {
                    if (user == null || user.getUserId() == null) {
                        continue;
                    }
                    dataMap.put(String.valueOf(user.getUserId()), displayName(user));
                }
            } else if (response != null) {
                log.warn("批量查询用户名称失败: {}", response.getMsg());
            }
        } catch (Exception e) {
            log.error("批量查询用户名称异常", e);
        }
        tableFieldMap.setDataMap(dataMap);
    }

    @Override
    public String column() {
        return TableColumnEnum.USER.getCode();
    }

    private String displayName(UserVO user) {
        if (StringUtils.isNotBlank(user.getRealname())) {
            return user.getRealname();
        }
        if (StringUtils.isNotBlank(user.getNickname())) {
            return user.getNickname();
        }
        return StringUtils.defaultString(user.getUsername());
    }
}
