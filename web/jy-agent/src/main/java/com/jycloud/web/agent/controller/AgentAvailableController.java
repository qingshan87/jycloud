package com.jycloud.web.agent.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.agent.constant.AgentPermissionConstant;
import com.jycloud.api.agent.dto.AgentAvailableQueryDTO;
import com.jycloud.api.agent.vo.AgentAvailableVO;
import com.jycloud.service.agent.service.AgentAccessGrantService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.permission.annotation.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前用户可用 Agent 查询接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/agent/available")
@Tag(name = "[用户接口]-可用Agent", description = "当前用户有权使用的Agent")
public class AgentAvailableController {

    private final AgentAccessGrantService accessGrantService;

    /**
     * 分页查询当前用户可用 Agent。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Operation(summary = "分页查询当前用户可用Agent", description = AgentPermissionConstant.AGENT_USE)
    @GetMapping("/page")
    @RequirePermission(AgentPermissionConstant.AGENT_USE)
    public ServerResponse<IPage<AgentAvailableVO>> page(
            @ParameterObject @Validated AgentAvailableQueryDTO query) {
        return ServerResponse.successData(accessGrantService.pageAvailable(query));
    }

    /**
     * 查询当前用户可用 Agent 详情。
     *
     * @param agentId Agent定义ID
     * @return 可用Agent详情
     */
    @Operation(summary = "查询当前用户可用Agent详情", description = AgentPermissionConstant.AGENT_USE)
    @GetMapping("/{agentId}")
    @RequirePermission(AgentPermissionConstant.AGENT_USE)
    public ServerResponse<AgentAvailableVO> detail(@PathVariable Long agentId) {
        return ServerResponse.successData(accessGrantService.getAvailableDetail(agentId));
    }
}
