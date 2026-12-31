package com.jycloud.web.agent.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.agent.constant.AgentPermissionConstant;
import com.jycloud.api.agent.dto.AgentRunAuditQueryDTO;
import com.jycloud.api.agent.vo.AgentRunAuditDetailVO;
import com.jycloud.api.agent.vo.AgentRunAuditOverviewVO;
import com.jycloud.api.agent.vo.AgentRunAuditPageVO;
import com.jycloud.api.agent.vo.AgentRunAuditSummaryVO;
import com.jycloud.service.agent.service.AgentRunService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Agent 运行审计接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/audit/run")
@Tag(name = "[系统接口]-Agent运行审计", description = "查询运行记录、Token用量和工具调用摘要")
public class AgentRunAuditController {

    private final AgentRunService runService;

    /**
     * 分页查询当前租户运行明细；参数条件同时作用于汇总和趋势接口。
     */
    @Operation(summary = "分页查询Agent运行审计", description = AgentPermissionConstant.AUDIT_VIEW)
    @GetMapping("/page")
    @RequirePermission(AgentPermissionConstant.AUDIT_VIEW)
    public ServerResponse<IPage<AgentRunAuditPageVO>> page(
            @Valid @ParameterObject AgentRunAuditQueryDTO query) {
        return ServerResponse.successData(runService.pageAudit(query));
    }

    /**
     * 汇总筛选范围内的运行数、状态和 Token。
     */
    @Operation(summary = "汇总Agent运行和Token用量", description = AgentPermissionConstant.AUDIT_VIEW)
    @GetMapping("/summary")
    @RequirePermission(AgentPermissionConstant.AUDIT_VIEW)
    public ServerResponse<AgentRunAuditSummaryVO> summary(
            @Valid @ParameterObject AgentRunAuditQueryDTO query) {
        return ServerResponse.successData(runService.summarizeAudit(query));
    }

    /**
     * 查询监控概览，包括排行、异常分布和趋势。
     */
    @Operation(summary = "查询Agent运行监控概览", description = AgentPermissionConstant.AUDIT_VIEW)
    @GetMapping("/overview")
    @RequirePermission(AgentPermissionConstant.AUDIT_VIEW)
    public ServerResponse<AgentRunAuditOverviewVO> overview(
            @Valid @ParameterObject AgentRunAuditQueryDTO query) {
        return ServerResponse.successData(runService.getAuditOverview(query));
    }

    /**
     * 查询单次运行及关联工具调用摘要。
     */
    @Operation(summary = "查询Agent运行审计详情", description = AgentPermissionConstant.AUDIT_VIEW)
    @GetMapping("/detail/{runId}")
    @RequirePermission(AgentPermissionConstant.AUDIT_VIEW)
    public ServerResponse<AgentRunAuditDetailVO> detail(@PathVariable Long runId) {
        return ServerResponse.successData(runService.getAuditDetail(runId));
    }
}
