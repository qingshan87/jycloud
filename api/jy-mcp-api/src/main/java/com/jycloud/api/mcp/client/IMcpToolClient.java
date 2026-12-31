package com.jycloud.api.mcp.client;

import com.jycloud.api.mcp.vo.McpToolOptionVO;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.List;

/**
 * Agent 控制面调用的 MCP 工具内部客户端。
 */
@HttpExchange(url = IMcpToolClient.API_PREFIX, accept = "application/json")
public interface IMcpToolClient {

    String API_PREFIX = ServiceConstant.CLIENT_PATH_PREFIX + "/mcp-tool";

    /**
     * 查询当前用户可使用的已启用 MCP 工具。
     *
     * @return 工具选项
     */
    @GetExchange("/accessible")
    ServerResponse<List<McpToolOptionVO>> listAccessibleTools();
}
