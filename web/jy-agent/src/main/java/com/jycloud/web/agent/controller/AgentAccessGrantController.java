package com.jycloud.web.agent.controller;

import com.jycloud.api.agent.constant.AgentPermissionConstant;
import com.jycloud.api.agent.dto.AgentAccessGrantSaveDTO;
import com.jycloud.api.agent.vo.AgentGrantOverviewVO;
import com.jycloud.api.log.annotation.Log;
import com.jycloud.service.agent.service.AgentAccessGrantService;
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
import org.springframework.web.bind.annotation.RestController;

/**
 * Agent 可见范围与授权管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/agent/grant")
@Tag(name = "[系统接口]-Agent授权", description = "Agent公开范围和用户、角色、部门授权")
public class AgentAccessGrantController {

    private final AgentAccessGrantService accessGrantService;

    /**
     * 查询 Agent 授权清单。
     *
     * @param agentId Agent定义ID
     * @return 授权清单
     */
    @Operation(summary = "查询Agent授权清单", description = AgentPermissionConstant.AGENT_VIEW)
    @GetMapping("/{agentId}")
    @RequirePermission(AgentPermissionConstant.AGENT_VIEW)
    public ServerResponse<AgentGrantOverviewVO> overview(@PathVariable Long agentId) {
        return ServerResponse.successData(accessGrantService.getOverview(agentId));
    }

    /**
     * 批量新增授权对象。
     *
     * @param dto 授权请求
     * @return 操作结果
     */
    @Operation(summary = "新增Agent授权", description = AgentPermissionConstant.AGENT_GRANT_EDIT)
    @Log("新增Agent授权")
    @PostMapping("/save")
    @RequirePermission(AgentPermissionConstant.AGENT_GRANT_EDIT)
    public ServerResponse<Void> save(@Valid @RequestBody AgentAccessGrantSaveDTO dto) {
        accessGrantService.addGrants(dto);
        return ServerResponse.successMsg("授权成功");
    }

    /**
     * 批量撤销授权对象。
     *
     * @param dto 撤销请求
     * @return 操作结果
     */
    @Operation(summary = "撤销Agent授权", description = AgentPermissionConstant.AGENT_GRANT_EDIT)
    @Log("撤销Agent授权")
    @PostMapping("/delete")
    @RequirePermission(AgentPermissionConstant.AGENT_GRANT_EDIT)
    public ServerResponse<Void> delete(@Valid @RequestBody AgentAccessGrantSaveDTO dto) {
        accessGrantService.removeGrants(dto);
        return ServerResponse.successMsg("授权已撤销");
    }
}
