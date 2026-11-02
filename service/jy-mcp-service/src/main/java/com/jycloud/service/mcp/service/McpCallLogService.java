package com.jycloud.service.mcp.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.mcp.dto.McpCallLogQueryDTO;
import com.jycloud.api.mcp.entity.McpCallLog;

/**
 * <p>
 * MCP 调用审计服务类
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
public interface McpCallLogService extends IService<McpCallLog> {

    /**
     * 异步记录一次工具调用
     *
     * @param log 审计记录
     */
    void record(McpCallLog log);

    /**
     * 条件分页查询调用审计
     *
     * @param query 查询条件
     * @return 分页结果
     */
    IPage<McpCallLog> pageByCondition(McpCallLogQueryDTO query);
}
