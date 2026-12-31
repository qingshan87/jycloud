package com.jycloud.web.agent.controller;

import com.jycloud.api.agent.constant.AgentPermissionConstant;
import com.jycloud.api.agent.dto.AgentOperationsQueryDTO;
import com.jycloud.api.agent.vo.AgentOperationsOverviewVO;
import com.jycloud.service.agent.service.AgentOperationsService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.permission.annotation.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 智能体运营概览接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/operations")
@Tag(name = "[系统接口]-智能体运营", description = "租户内Agent使用、模型和工具运营概览")
public class AgentOperationsController {

    private final AgentOperationsService operationsService;

    /**
     * 查询当前租户最近 7/30/90 天的运营概览。
     */
    @Operation(summary = "查询智能体运营概览", description = AgentPermissionConstant.AGENT_VIEW)
    @GetMapping("/overview")
    @RequirePermission(AgentPermissionConstant.AGENT_VIEW)
    public ServerResponse<AgentOperationsOverviewVO> overview(
            @Valid @ParameterObject AgentOperationsQueryDTO query) {
        return ServerResponse.successData(operationsService.getOverview(query));
    }
}
