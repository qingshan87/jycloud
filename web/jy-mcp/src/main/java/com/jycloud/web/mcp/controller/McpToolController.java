package com.jycloud.web.mcp.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.log.annotation.Log;
import com.jycloud.api.mcp.dto.McpStatusDTO;
import com.jycloud.api.mcp.dto.McpToolQueryDTO;
import com.jycloud.api.mcp.dto.McpToolSaveDTO;
import com.jycloud.api.mcp.vo.McpToolOptionVO;
import com.jycloud.api.mcp.vo.McpToolVO;
import com.jycloud.api.mcp.vo.McpServiceOperationVO;
import com.jycloud.api.mcp.vo.McpToolDraftVO;
import com.jycloud.service.mcp.service.McpRoleToolService;
import com.jycloud.service.mcp.service.McpToolService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.permission.annotation.RequirePermission;
import com.jycloud.web.mcp.catalog.McpServiceApiCatalog;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * MCP 工具管理 Controller
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/mcp-tool")
@Tag(name = "[系统接口]-MCP工具管理", description = "MCP工具相关接口")
public class McpToolController {

    private static final String PERM_PREFIX = ServiceConstant.MCP_NAME + ":mcp-tool:";

    private final McpToolService toolService;
    private final McpRoleToolService roleToolService;
    private final DiscoveryClient discoveryClient;
    private final McpServiceApiCatalog serviceApiCatalog;

    @Operation(summary = "条件分页查询MCP工具列表", description = PERM_PREFIX + "view")
    @GetMapping("/page")
    @RequirePermission(PERM_PREFIX + "view")
    public ServerResponse<IPage<McpToolVO>> page(@ParameterObject @Validated McpToolQueryDTO query) {
        return ServerResponse.successData(toolService.pageByCondition(query).convert(McpToolVO::from));
    }

    @Operation(summary = "查询MCP工具详情", description = PERM_PREFIX + "view")
    @GetMapping("/detail/{id}")
    @RequirePermission(PERM_PREFIX + "view")
    public ServerResponse<McpToolVO> detail(@PathVariable Long id) {
        return ServerResponse.successData(McpToolVO.from(toolService.getDetail(id)));
    }

    @Operation(summary = "查询当前用户可分配的工具", description = ServiceConstant.MCP_NAME + ":mcp-role-tool:edit")
    @GetMapping("/enabled")
    @RequirePermission(ServiceConstant.MCP_NAME + ":mcp-role-tool:edit")
    public ServerResponse<List<McpToolOptionVO>> enabled() {
        Long userId = Long.valueOf(UserContext.getUserId());
        return ServerResponse.successData(toolService.listEnabledByIds(
                        roleToolService.listAssignableToolIds(userId, UserContext.getTenantId()))
                .stream().map(McpToolOptionVO::from).toList());
    }

    @Operation(summary = "查询内部服务列表", description = PERM_PREFIX + "view")
    @GetMapping("/target-services")
    @RequirePermission(PERM_PREFIX + "view")
    public ServerResponse<List<String>> targetServices() {
        try {
            return ServerResponse.successData(discoveryClient.getServices().stream()
                    .filter(StringUtils::isNotBlank)
                    .map(StringUtils::trim)
                    .distinct()
                    .sorted()
                    .toList());
        } catch (Exception e) {
            log.warn("【MCP】获取内部服务列表失败，返回空列表", e);
            return ServerResponse.successData(List.of());
        }
    }

    @Operation(summary = "查询内部服务接口列表", description = PERM_PREFIX + "view")
    @GetMapping("/target-services/{serviceName}/operations")
    @RequirePermission(PERM_PREFIX + "view")
    public ServerResponse<List<McpServiceOperationVO>> serviceOperations(
            @PathVariable String serviceName) {
        return ServerResponse.successData(serviceApiCatalog.listOperations(serviceName));
    }

    @Operation(summary = "根据内部服务接口生成MCP工具草稿", description = PERM_PREFIX + "view")
    @GetMapping("/target-services/{serviceName}/operations/draft")
    @RequirePermission(PERM_PREFIX + "view")
    public ServerResponse<McpToolDraftVO> serviceOperationDraft(
            @PathVariable String serviceName,
            @RequestParam String httpMethod,
            @RequestParam String path) {
        return ServerResponse.successData(serviceApiCatalog.buildDraft(serviceName, httpMethod, path));
    }

    @Operation(summary = "新增MCP工具", description = PERM_PREFIX + "edit")
    @Log("新增MCP工具")
    @PostMapping("/create")
    @RequirePermission(PERM_PREFIX + "edit")
    public ServerResponse<Long> create(@Validated @RequestBody McpToolSaveDTO dto) {
        return ServerResponse.successData(toolService.createTool(dto));
    }

    @Operation(summary = "修改MCP工具", description = PERM_PREFIX + "edit")
    @Log("修改MCP工具")
    @PostMapping("/update/{id}")
    @RequirePermission(PERM_PREFIX + "edit")
    public ServerResponse<Void> update(@PathVariable Long id,
                                       @Validated @RequestBody McpToolSaveDTO dto) {
        toolService.updateTool(id, dto);
        return ServerResponse.successMsg("修改成功");
    }

    @Operation(summary = "修改MCP工具状态", description = PERM_PREFIX + "edit")
    @Log("修改MCP工具状态")
    @PostMapping("/status/{id}")
    @RequirePermission(PERM_PREFIX + "edit")
    public ServerResponse<Void> status(@PathVariable Long id,
                                       @Validated @RequestBody McpStatusDTO dto) {
        toolService.changeStatus(id, dto.getStatus());
        return ServerResponse.successMsg("操作成功");
    }

    @Operation(summary = "删除MCP工具", description = PERM_PREFIX + "edit")
    @Log("删除MCP工具")
    @PostMapping("/delete/{id}")
    @RequirePermission(PERM_PREFIX + "edit")
    public ServerResponse<Void> delete(@PathVariable Long id) {
        toolService.deleteTool(id);
        return ServerResponse.successMsg("删除成功");
    }
}
