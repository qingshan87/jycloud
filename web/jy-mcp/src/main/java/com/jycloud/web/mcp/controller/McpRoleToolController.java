package com.jycloud.web.mcp.controller;

import com.jycloud.api.log.annotation.Log;
import com.jycloud.api.mcp.dto.McpRoleToolSaveDTO;
import com.jycloud.service.mcp.service.McpRoleToolService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.permission.annotation.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

/**
 * MCP 角色工具授权 Controller
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/mcp-role-tool")
@Tag(name = "[系统接口]-MCP角色工具授权", description = "MCP角色工具授权相关接口")
public class McpRoleToolController {

    private static final String PERM_PREFIX = ServiceConstant.MCP_NAME + ":mcp-role-tool:";

    private final McpRoleToolService roleToolService;

    @Operation(summary = "查询角色已绑定的MCP工具", description = PERM_PREFIX + "edit")
    @GetMapping("/{roleId}")
    @RequirePermission(PERM_PREFIX + "edit")
    public ServerResponse<Set<Long>> list(@PathVariable Long roleId) {
        return ServerResponse.successData(roleToolService.listToolIdsByRoleIds(Set.of(roleId)));
    }

    @Operation(summary = "保存MCP角色工具授权", description = PERM_PREFIX + "edit")
    @Log("保存MCP角色工具授权")
    @PostMapping("/save")
    @RequirePermission(PERM_PREFIX + "edit")
    public ServerResponse<Void> save(@Validated @RequestBody McpRoleToolSaveDTO dto) {
        roleToolService.saveRoleTools(dto);
        return ServerResponse.successMsg("保存成功");
    }
}
