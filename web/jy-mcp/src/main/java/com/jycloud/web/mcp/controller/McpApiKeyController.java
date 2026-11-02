package com.jycloud.web.mcp.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.log.annotation.Log;
import com.jycloud.api.mcp.dto.McpApiKeyCreateDTO;
import com.jycloud.api.mcp.dto.McpApiKeyQueryDTO;
import com.jycloud.api.mcp.dto.McpApiKeyRenewDTO;
import com.jycloud.api.mcp.dto.McpApiKeyUpdateDTO;
import com.jycloud.api.mcp.entity.McpUserApiKey;
import com.jycloud.api.mcp.vo.McpUserApiKeySecretVo;
import com.jycloud.service.mcp.service.McpUserApiKeyService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.permission.annotation.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * MCP API Key 管理 Controller
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/mcp-api-key")
@Tag(name = "[系统接口]-MCP API Key管理", description = "MCP API Key相关接口")
public class McpApiKeyController {

    private static final String PERM_PREFIX = ServiceConstant.MCP_NAME + ":mcp-api-key:";

    private final McpUserApiKeyService mcpUserApiKeyService;

    @Operation(summary = "条件分页查询MCP API Key", description = PERM_PREFIX + "view")
    @GetMapping("/page")
    @RequirePermission(PERM_PREFIX + "view")
    public ServerResponse<IPage<McpUserApiKey>> page(@ParameterObject @Validated McpApiKeyQueryDTO query) {
        return ServerResponse.successData(mcpUserApiKeyService.pageByCondition(query));
    }

    @Operation(summary = "生成MCP API Key", description = PERM_PREFIX + "edit")
    @Log("生成MCP API Key")
    @PostMapping("/create")
    @RequirePermission(PERM_PREFIX + "edit")
    public ServerResponse<McpUserApiKeySecretVo> create(@Validated @RequestBody McpApiKeyCreateDTO dto) {
        return ServerResponse.successData(mcpUserApiKeyService.createApiKey(dto));
    }

    @Operation(summary = "修改MCP API Key备注或状态", description = PERM_PREFIX + "edit")
    @Log("修改MCP API Key")
    @PostMapping("/update/{id}")
    @RequirePermission(PERM_PREFIX + "edit")
    public ServerResponse<Void> update(@PathVariable Long id,
                                       @Validated @RequestBody McpApiKeyUpdateDTO dto) {
        mcpUserApiKeyService.updateKey(id, dto);
        return ServerResponse.successMsg("修改成功");
    }

    @Operation(summary = "通过API KEY查看MCP API Key详情")
    @GetMapping("/detail/{apiKey}")
    public ServerResponse<McpUserApiKey> detail(@PathVariable String apiKey) {
        return ServerResponse.successData(mcpUserApiKeyService.getByApiKey(apiKey));
    }

    @Operation(summary = "查看MCP API Key明文", description = PERM_PREFIX + "reveal")
    @Log("查看MCP API Key明文")
    @GetMapping("/reveal/{id}")
    @RequirePermission(PERM_PREFIX + "reveal")
    public ServerResponse<McpUserApiKeySecretVo> reveal(@PathVariable Long id) {
        return ServerResponse.successData(mcpUserApiKeyService.revealApiKey(id));
    }

    @Operation(summary = "设置MCP API Key有效期", description = PERM_PREFIX + "edit")
    @Log("设置MCP API Key有效期")
    @PostMapping("/renew/{id}")
    @RequirePermission(PERM_PREFIX + "edit")
    public ServerResponse<Void> renew(@PathVariable Long id,
                                      @Validated @RequestBody McpApiKeyRenewDTO dto) {
        mcpUserApiKeyService.renew(id, dto.getExpiresAt());
        return ServerResponse.successMsg("有效期修改成功");
    }

    @Operation(summary = "删除MCP API Key", description = PERM_PREFIX + "edit")
    @Log("删除MCP API Key")
    @PostMapping("/delete/{id}")
    @RequirePermission(PERM_PREFIX + "edit")
    public ServerResponse<Void> delete(@PathVariable Long id) {
        mcpUserApiKeyService.deleteApiKey(id);
        return ServerResponse.successMsg("删除成功");
    }
}
