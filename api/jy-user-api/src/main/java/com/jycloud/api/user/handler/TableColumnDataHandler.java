package com.jycloud.api.user.handler;

import com.jycloud.api.user.dto.TableFieldMapDto;

/**
 * 表格字段翻译数据处理器。
 */
public interface TableColumnDataHandler {

    /**
     * 获取当前映射类型对应的数据。
     *
     * @param tableFieldMap 字段映射及待查询 ID
     * @param tenantId      当前租户 ID
     */
    void dataHandler(TableFieldMapDto tableFieldMap, String tenantId);

    /**
     * 当前处理器支持的映射类型。
     */
    String column();
}
