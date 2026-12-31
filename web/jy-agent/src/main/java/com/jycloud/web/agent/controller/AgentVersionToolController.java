package com.jycloud.web.agent.controller;

import com.jycloud.api.agent.constant.AgentPermissionConstant;
import com.jycloud.api.agent.dto.AgentVersionToolSaveDTO;
import com.jycloud.api.agent.vo.AgentToolOptionVO;
import com.jycloud.api.agent.vo.AgentVersionToolVO;
import com.jycloud.api.log.annotation.Log;
import com.jycloud.service.agent.service.AgentVersionToolService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.permission.annotation.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Agent 版本工具绑定接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/agent/version/tool")
@Tag(name = "[系统接口]-Agent工具", description = "Agent草稿版本的MCP工具绑定")
public class AgentVersionToolController {

    private final AgentVersionToolService versionToolService;

    /**
     * 查询当前管理员可绑定的 MCP 工具。
     *
     * @param keyword 工具编码、名称或说明关键字
     * @return 工具选项
     */
    @Operation(summary = "查询Agent可绑定工具", description = AgentPermissionConstant.AGENT_VIEW)
    @GetMapping("/available")
    @RequirePermission(AgentPermissionConstant.AGENT_VIEW)
    public ServerResponse<List<AgentToolOptionVO>> available(
            @RequestParam(value = "keyword", required = false) String keyword) {
        return ServerResponse.successData(versionToolService.listAvailableTools(keyword));
    }

    /**
     * 查询版本已绑定工具。
     *
     * @param versionId Agent版本ID
     * @return 工具绑定
     */
    @Operation(summary = "查询Agent版本工具绑定", description = AgentPermissionConstant.AGENT_VIEW)
    @GetMapping("/{versionId}")
    @RequirePermission(AgentPermissionConstant.AGENT_VIEW)
    public ServerResponse<List<AgentVersionToolVO>> list(@PathVariable Long versionId) {
        return ServerResponse.successData(versionToolService.listByVersionId(versionId));
    }

    /**
     * 覆盖保存草稿版本的工具绑定。
     *
     * @param dto 保存请求
     * @return 操作结果
     */
    @Operation(summary = "保存Agent版本工具绑定", description = AgentPermissionConstant.AGENT_EDIT)
    @Log("保存Agent版本工具绑定")
    @PostMapping("/save")
    @RequirePermission(AgentPermissionConstant.AGENT_EDIT)
    public ServerResponse<Void> save(@Valid @RequestBody AgentVersionToolSaveDTO dto) {
        versionToolService.saveBindings(dto);
        return ServerResponse.successMsg("工具绑定保存成功");
    }
}
