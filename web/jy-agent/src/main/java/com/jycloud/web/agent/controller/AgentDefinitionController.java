package com.jycloud.web.agent.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.agent.constant.AgentPermissionConstant;
import com.jycloud.api.agent.dto.AgentDefinitionQueryDTO;
import com.jycloud.api.agent.dto.AgentDefinitionSaveDTO;
import com.jycloud.api.agent.dto.AgentDefinitionStatusDTO;
import com.jycloud.api.agent.vo.AgentDefinitionVO;
import com.jycloud.api.log.annotation.Log;
import com.jycloud.service.agent.service.AgentDefinitionService;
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
 * 租户 Agent 定义管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/agent")
@Tag(name = "[系统接口]-Agent定义", description = "租户Agent基础信息和状态管理")
public class AgentDefinitionController {

    private final AgentDefinitionService definitionService;

    /**
     * 分页查询 Agent 定义。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Operation(summary = "分页查询Agent", description = AgentPermissionConstant.AGENT_VIEW)
    @GetMapping("/page")
    @RequirePermission(AgentPermissionConstant.AGENT_VIEW)
    public ServerResponse<IPage<AgentDefinitionVO>> page(
            @ParameterObject @Validated AgentDefinitionQueryDTO query) {
        return ServerResponse.successData(definitionService.pageByCondition(query));
    }

    /**
     * 查询 Agent 定义详情。
     *
     * @param id Agent定义ID
     * @return Agent详情
     */
    @Operation(summary = "查询Agent详情", description = AgentPermissionConstant.AGENT_VIEW)
    @GetMapping("/detail/{id}")
    @RequirePermission(AgentPermissionConstant.AGENT_VIEW)
    public ServerResponse<AgentDefinitionVO> detail(@PathVariable Long id) {
        return ServerResponse.successData(definitionService.getDetail(id));
    }

    /**
     * 创建 Agent 定义草稿。
     *
     * @param dto 保存请求
     * @return Agent定义ID
     */
    @Operation(summary = "创建Agent", description = AgentPermissionConstant.AGENT_EDIT)
    @Log("创建Agent")
    @PostMapping("/create")
    @RequirePermission(AgentPermissionConstant.AGENT_EDIT)
    public ServerResponse<Long> create(@Valid @RequestBody AgentDefinitionSaveDTO dto) {
        return ServerResponse.successData(definitionService.createDefinition(dto));
    }

    /**
     * 修改未发布 Agent 的基础信息。
     *
     * @param id Agent定义ID
     * @param dto 保存请求
     * @return 操作结果
     */
    @Operation(summary = "修改Agent", description = AgentPermissionConstant.AGENT_EDIT)
    @Log("修改Agent")
    @PostMapping("/update/{id}")
    @RequirePermission(AgentPermissionConstant.AGENT_EDIT)
    public ServerResponse<Void> update(
            @PathVariable Long id, @Valid @RequestBody AgentDefinitionSaveDTO dto) {
        definitionService.updateDefinition(id, dto);
        return ServerResponse.successMsg("修改成功");
    }

    /**
     * 启用或停用 Agent。
     *
     * @param id Agent定义ID
     * @param dto 目标状态
     * @return 操作结果
     */
    @Operation(summary = "修改Agent状态", description = AgentPermissionConstant.AGENT_PUBLISH)
    @Log("修改Agent状态")
    @PostMapping("/status/{id}")
    @RequirePermission(AgentPermissionConstant.AGENT_PUBLISH)
    public ServerResponse<Void> status(
            @PathVariable Long id, @Valid @RequestBody AgentDefinitionStatusDTO dto) {
        definitionService.changeStatus(id, dto.getStatus());
        return ServerResponse.successMsg("操作成功");
    }

    /**
     * 删除没有已发布版本的 Agent。
     *
     * @param id Agent定义ID
     * @return 操作结果
     */
    @Operation(summary = "删除Agent", description = AgentPermissionConstant.AGENT_EDIT)
    @Log("删除Agent")
    @PostMapping("/delete/{id}")
    @RequirePermission(AgentPermissionConstant.AGENT_EDIT)
    public ServerResponse<Void> delete(@PathVariable Long id) {
        definitionService.deleteDefinition(id);
        return ServerResponse.successMsg("删除成功");
    }
}
