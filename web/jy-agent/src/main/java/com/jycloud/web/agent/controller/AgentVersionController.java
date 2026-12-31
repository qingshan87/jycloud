package com.jycloud.web.agent.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.agent.constant.AgentPermissionConstant;
import com.jycloud.api.agent.dto.AgentVersionPublishDTO;
import com.jycloud.api.agent.dto.AgentVersionQueryDTO;
import com.jycloud.api.agent.dto.AgentVersionSaveDTO;
import com.jycloud.api.agent.vo.AgentVersionVO;
import com.jycloud.api.log.annotation.Log;
import com.jycloud.service.agent.service.AgentVersionService;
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
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 租户 Agent 版本管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/agent/version")
@Tag(name = "[系统接口]-Agent版本", description = "Agent草稿版本、发布和历史版本管理")
public class AgentVersionController {

    private final AgentVersionService versionService;

    /**
     * 分页查询 Agent 版本。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Operation(summary = "分页查询Agent版本", description = AgentPermissionConstant.AGENT_VIEW)
    @GetMapping("/page")
    @RequirePermission(AgentPermissionConstant.AGENT_VIEW)
    public ServerResponse<IPage<AgentVersionVO>> page(
            @ParameterObject @Validated AgentVersionQueryDTO query) {
        return ServerResponse.successData(versionService.pageByCondition(query));
    }

    /**
     * 查询 Agent 版本详情。
     *
     * @param id 版本ID
     * @return 版本详情
     */
    @Operation(summary = "查询Agent版本详情", description = AgentPermissionConstant.AGENT_VIEW)
    @GetMapping("/detail/{id}")
    @RequirePermission(AgentPermissionConstant.AGENT_VIEW)
    public ServerResponse<AgentVersionVO> detail(@PathVariable Long id) {
        return ServerResponse.successData(versionService.getDetail(id));
    }

    /**
     * 保存 Agent 草稿版本。
     *
     * @param dto 保存请求
     * @return 版本ID
     */
    @Operation(summary = "保存Agent草稿版本", description = AgentPermissionConstant.AGENT_EDIT)
    @Log("保存Agent草稿版本")
    @PostMapping("/save")
    @RequirePermission(AgentPermissionConstant.AGENT_EDIT)
    public ServerResponse<Long> save(@Valid @RequestBody AgentVersionSaveDTO dto) {
        return ServerResponse.successData(versionService.saveDraft(dto));
    }

    /**
     * 删除 Agent 当前草稿，不影响当前发布和历史发布版本。
     *
     * @param agentId Agent定义ID
     * @return 操作结果
     */
    @Operation(summary = "删除Agent草稿版本", description = AgentPermissionConstant.AGENT_EDIT)
    @Log("删除Agent草稿版本")
    @PostMapping("/draft/delete/{agentId}")
    @RequirePermission(AgentPermissionConstant.AGENT_EDIT)
    public ServerResponse<Void> deleteDraft(@PathVariable Long agentId) {
        versionService.deleteDraft(agentId);
        return ServerResponse.successMsg("Agent草稿已删除");
    }

    /**
     * 发布 Agent 草稿版本。
     *
     * @param dto 发布请求
     * @return 操作结果
     */
    @Operation(summary = "发布Agent版本", description = AgentPermissionConstant.AGENT_PUBLISH)
    @Log("发布Agent版本")
    @PostMapping("/publish")
    @RequirePermission(AgentPermissionConstant.AGENT_PUBLISH)
    public ServerResponse<Void> publish(@Valid @RequestBody AgentVersionPublishDTO dto) {
        versionService.publish(dto);
        return ServerResponse.successMsg("发布成功");
    }
}
