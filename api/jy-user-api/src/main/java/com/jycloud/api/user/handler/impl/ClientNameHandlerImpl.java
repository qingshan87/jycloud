package com.jycloud.api.user.handler.impl;

import com.jycloud.api.user.client.IAppClient;
import com.jycloud.api.user.constant.TableColumnEnum;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.api.user.handler.TableColumnDataHandler;
import com.jycloud.api.user.vo.ClientNameVO;
import com.jycloud.tool.common.api.ServerResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 应用 ID 到应用展示名称的处理器。
 */
@Slf4j
@RequiredArgsConstructor
public class ClientNameHandlerImpl implements TableColumnDataHandler {

    private final IAppClient appClient;

    @Override
    public void dataHandler(TableFieldMapDto tableFieldMap, String tenantId) {
        Map<String, Object> dataMap = new HashMap<>();
        try {
            ServerResponse<List<ClientNameVO>> response =
                    appClient.getClientsByIds(tableFieldMap.getFieldIds());
            if (ServerResponse.isSuccess(response) && response.getData() != null) {
                for (ClientNameVO client : response.getData()) {
                    if (client == null || StringUtils.isBlank(client.getClientId())) {
                        continue;
                    }
                    dataMap.put(client.getClientId(), StringUtils.defaultString(client.getClientName()));
                }
            } else if (response != null) {
                log.warn("批量查询应用名称失败: {}", response.getMsg());
            }
        } catch (Exception e) {
            log.error("批量查询应用名称异常", e);
        }
        tableFieldMap.setDataMap(dataMap);
    }

    @Override
    public String column() {
        return TableColumnEnum.CLIENT.getCode();
    }
}
