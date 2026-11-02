package com.jycloud.web.mcp.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.mcp.dto.McpCallLogQueryDTO;
import com.jycloud.api.mcp.entity.McpCallLog;
import com.jycloud.service.mcp.service.McpCallLogService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.permission.annotation.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * MCP 调用审计 Controller
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/mcp-call-log")
@Tag(name = "[系统接口]-MCP调用审计", description = "MCP工具调用审计相关接口")
public class McpCallLogController {

    private static final String PERM_PREFIX = ServiceConstant.MCP_NAME + ":mcp-call-log:";

    private final McpCallLogService callLogService;

    @Operation(summary = "条件分页查询MCP调用审计", description = PERM_PREFIX + "view")
    @GetMapping("/page")
    @RequirePermission(PERM_PREFIX + "view")
    public ServerResponse<IPage<McpCallLog>> page(@ParameterObject @Validated McpCallLogQueryDTO query) {
        McpCallLogQueryDTO safeQuery = query == null ? new McpCallLogQueryDTO() : query;
        safeQuery.setTenantId(UserContext.getTenantId());
        return ServerResponse.successData(callLogService.pageByCondition(safeQuery));
    }
}
