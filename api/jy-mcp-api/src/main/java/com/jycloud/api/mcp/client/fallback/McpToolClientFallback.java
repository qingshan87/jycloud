package com.jycloud.api.mcp.client.fallback;

import com.jycloud.api.mcp.client.IMcpToolClient;
import com.jycloud.api.mcp.vo.McpToolOptionVO;
import com.jycloud.tool.common.api.ResponseCode;
import com.jycloud.tool.common.api.ServerResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * MCP 工具查询失败兜底。
 */
@Slf4j
@RequiredArgsConstructor
public class McpToolClientFallback implements IMcpToolClient {

    private final IMcpToolClient delegate;

    @Override
    public ServerResponse<List<McpToolOptionVO>> listAccessibleTools() {
        try {
            return delegate.listAccessibleTools();
        } catch (Exception e) {
            log.error("查询当前用户可用MCP工具失败", e);
            return ServerResponse.errorResponseCode(ResponseCode.SYSTEM_INTERNAL_ERROR);
        }
    }
}
