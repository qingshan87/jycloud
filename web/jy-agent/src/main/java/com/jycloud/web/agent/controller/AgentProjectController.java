package com.jycloud.web.agent.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.agent.dto.AgentProjectContextConfirmDTO;
import com.jycloud.api.agent.dto.AgentProjectContextFormDTO;
import com.jycloud.api.agent.dto.AgentProjectContextQueryDTO;
import com.jycloud.api.agent.dto.AgentProjectContextStatusDTO;
import com.jycloud.api.agent.dto.AgentProjectFormDTO;
import com.jycloud.api.agent.dto.AgentProjectQueryDTO;
import com.jycloud.api.agent.dto.AgentProjectStatusDTO;
import com.jycloud.api.agent.vo.AgentProjectContextVO;
import com.jycloud.api.agent.vo.AgentProjectVO;
import com.jycloud.service.agent.service.AgentProjectContextService;
import com.jycloud.service.agent.service.AgentProjectService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 当前用户个人项目接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/agent/project")
@Tag(name = "[用户接口]-个人项目", description = "当前用户个人项目和项目上下文")
public class AgentProjectController {

    private final AgentProjectService projectService;
    private final AgentProjectContextService contextService;

    /**
     * 分页查询当前用户本人的项目。
     */
    @Operation(summary = "分页查询本人项目")
    @GetMapping("/page")
    public ServerResponse<IPage<AgentProjectVO>> page(
            @Valid @ParameterObject AgentProjectQueryDTO query) {
        return ServerResponse.successData(projectService.pageOwnedProjects(query));
    }

    /**
     * 查询当前用户本人项目详情和有效上下文数量。
     */
    @Operation(summary = "查询本人项目详情")
    @GetMapping("/detail/{projectId}")
    public ServerResponse<AgentProjectVO> detail(@PathVariable Long projectId) {
        return ServerResponse.successData(projectService.getOwnedProject(projectId));
    }

    /**
     * 创建当前用户项目，项目默认启用。
     */
    @Operation(summary = "创建项目")
    @PostMapping("/create")
    public ServerResponse<Long> create(@Valid @RequestBody AgentProjectFormDTO dto) {
        return ServerResponse.successData(projectService.createProject(dto));
    }

    /**
     * 修改当前用户项目基础信息。
     */
    @Operation(summary = "修改项目")
    @PostMapping("/update/{projectId}")
    public ServerResponse<Void> update(
            @PathVariable Long projectId,
            @Valid @RequestBody AgentProjectFormDTO dto) {
        projectService.updateProject(projectId, dto);
        return ServerResponse.successMsg("项目已更新");
    }

    /**
     * 启用或停用当前用户项目。
     */
    @Operation(summary = "启用或停用项目")
    @PostMapping("/status/{projectId}")
    public ServerResponse<Void> status(
            @PathVariable Long projectId,
            @Valid @RequestBody AgentProjectStatusDTO dto) {
        projectService.changeProjectStatus(projectId, dto.getStatus());
        return ServerResponse.successMsg("项目状态已更新");
    }

    /**
     * 删除无会话的当前用户项目及其上下文。
     */
    @Operation(summary = "删除项目")
    @PostMapping("/delete/{projectId}")
    public ServerResponse<Void> delete(@PathVariable Long projectId) {
        projectService.deleteProject(projectId);
        return ServerResponse.successMsg("项目已删除");
    }

    /**
     * 分页查询项目上下文。
     */
    @Operation(summary = "分页查询项目上下文")
    @GetMapping("/context/page/{projectId}")
    public ServerResponse<IPage<AgentProjectContextVO>> contextPage(
            @PathVariable Long projectId,
            @Valid @ParameterObject AgentProjectContextQueryDTO query) {
        return ServerResponse.successData(
                contextService.pageOwnedProjectContexts(projectId, query));
    }

    /**
     * 用户手工新增项目上下文。
     */
    @Operation(summary = "新增项目上下文")
    @PostMapping("/context/create/{projectId}")
    public ServerResponse<Long> createContext(
            @PathVariable Long projectId,
            @Valid @RequestBody AgentProjectContextFormDTO dto) {
        return ServerResponse.successData(contextService.createContext(projectId, dto));
    }

    /**
     * 修改非待确认项目上下文。
     */
    @Operation(summary = "修改项目上下文")
    @PostMapping("/context/update/{projectId}/{contextId}")
    public ServerResponse<Void> updateContext(
            @PathVariable Long projectId,
            @PathVariable Long contextId,
            @Valid @RequestBody AgentProjectContextFormDTO dto) {
        contextService.updateContext(projectId, contextId, dto);
        return ServerResponse.successMsg("项目上下文已更新");
    }

    /**
     * 启用或停用项目上下文。
     */
    @Operation(summary = "启用或停用项目上下文")
    @PostMapping("/context/status/{projectId}/{contextId}")
    public ServerResponse<Void> contextStatus(
            @PathVariable Long projectId,
            @PathVariable Long contextId,
            @Valid @RequestBody AgentProjectContextStatusDTO dto) {
        contextService.changeContextStatus(projectId, contextId, dto.getStatus());
        return ServerResponse.successMsg("项目上下文状态已更新");
    }

    /**
     * 删除项目上下文。
     */
    @Operation(summary = "删除项目上下文")
    @PostMapping("/context/delete/{projectId}/{contextId}")
    public ServerResponse<Void> deleteContext(
            @PathVariable Long projectId,
            @PathVariable Long contextId) {
        contextService.deleteContext(projectId, contextId);
        return ServerResponse.successMsg("项目上下文已删除");
    }

    /**
     * 批准或拒绝 Agent 提议的项目上下文。
     */
    @Operation(summary = "确认Agent提议的项目上下文")
    @PostMapping("/context/confirm/{projectId}/{contextId}")
    public ServerResponse<Void> confirmContext(
            @PathVariable Long projectId,
            @PathVariable Long contextId,
            @Valid @RequestBody AgentProjectContextConfirmDTO dto) {
        contextService.confirmProposal(projectId, contextId, dto.getApproved());
        return ServerResponse.successMsg("项目上下文提议已处理");
    }
}
