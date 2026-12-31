package com.jycloud.web.mcp.controller;

import com.jycloud.api.mcp.vo.McpToolOptionVO;
import com.jycloud.service.mcp.service.McpRoleToolService;
import com.jycloud.service.mcp.service.McpToolService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.common.context.UserContext;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 供 Agent 控制面查询当前用户可使用的 MCP 工具。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.CLIENT_PATH_PREFIX + "/mcp-tool")
@Tag(name = "[Client内部接口]-MCP工具", description = "供Agent控制面查询用户可用工具")
public class McpToolInternalController {

    private final McpToolService toolService;
    private final McpRoleToolService roleToolService;

    /**
     * 查询当前用户可使用的已启用工具。
     *
     * @return 工具选项
     */
    @Operation(summary = "查询当前用户可使用的MCP工具")
    @GetMapping("/accessible")
    public ServerResponse<List<McpToolOptionVO>> accessible() {
        Long userId = Long.valueOf(UserContext.getUserId());
        return ServerResponse.successData(toolService.listEnabledByIds(
                        roleToolService.listAccessibleToolIds(userId, UserContext.getTenantId()))
                .stream()
                .map(McpToolOptionVO::from)
                .toList());
    }
}
