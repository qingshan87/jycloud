package com.jycloud.web.agent.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.agent.constant.AgentPermissionConstant;
import com.jycloud.api.agent.dto.AgentModelConfigQueryDTO;
import com.jycloud.api.agent.dto.AgentModelConfigSaveDTO;
import com.jycloud.api.agent.dto.AgentModelConfigStatusDTO;
import com.jycloud.api.agent.dto.AgentModelTestDTO;
import com.jycloud.api.agent.dto.AgentModelTestQueryDTO;
import com.jycloud.api.agent.vo.AgentModelConfigAffectedAgentVO;
import com.jycloud.api.agent.vo.AgentModelConfigOptionVO;
import com.jycloud.api.agent.vo.AgentModelTestVO;
import com.jycloud.api.agent.vo.AgentModelTestResultVO;
import com.jycloud.api.agent.vo.AgentModelConfigVO;
import com.jycloud.api.log.annotation.Log;
import com.jycloud.service.agent.service.AgentModelConfigService;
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

import java.util.List;

/**
 * 租户模型接入配置管理接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/model-config")
@Tag(name = "[系统接口]-Agent模型接入配置", description = "租户模型API Key和连接配置管理")
public class AgentModelConfigController {

    private final AgentModelConfigService modelConfigService;

    /**
     * 分页查询模型接入配置。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Operation(summary = "分页查询模型接入配置", description = AgentPermissionConstant.MODEL_CONFIG_VIEW)
    @GetMapping("/page")
    @RequirePermission(AgentPermissionConstant.MODEL_CONFIG_VIEW)
    public ServerResponse<IPage<AgentModelConfigVO>> page(
            @ParameterObject @Validated AgentModelConfigQueryDTO query) {
        return ServerResponse.successData(
                modelConfigService.pageByCondition(query).convert(AgentModelConfigVO::from));
    }

    /**
     * 查询模型接入配置详情。
     *
     * @param id 配置 ID
     * @return 脱敏配置详情
     */
    @Operation(summary = "查询模型接入配置详情", description = AgentPermissionConstant.MODEL_CONFIG_VIEW)
    @GetMapping("/detail/{id}")
    @RequirePermission(AgentPermissionConstant.MODEL_CONFIG_VIEW)
    public ServerResponse<AgentModelConfigVO> detail(@PathVariable Long id) {
        return ServerResponse.successData(
                AgentModelConfigVO.from(modelConfigService.getDetail(id)));
    }

    /**
     * 查询当前可绑定的已发布模型接入配置。
     *
     * @return 已发布且凭证未过期的配置选项
     */
    @Operation(summary = "查询可绑定的模型接入配置", description = AgentPermissionConstant.MODEL_CONFIG_VIEW)
    @GetMapping("/published")
    @RequirePermission(AgentPermissionConstant.MODEL_CONFIG_VIEW)
    public ServerResponse<List<AgentModelConfigOptionVO>> published() {
        return ServerResponse.successData(modelConfigService.listPublished().stream()
                .map(AgentModelConfigOptionVO::from)
                .toList());
    }

    /**
     * 查询引用模型接入配置的 Agent 版本。
     *
     * @param id 配置 ID
     * @return 受影响 Agent 版本清单
     */
    @Operation(summary = "查询受影响Agent版本", description = AgentPermissionConstant.MODEL_CONFIG_VIEW)
    @GetMapping("/affected-agents/{id}")
    @RequirePermission(AgentPermissionConstant.MODEL_CONFIG_VIEW)
    public ServerResponse<List<AgentModelConfigAffectedAgentVO>> affectedAgents(
            @PathVariable Long id) {
        return ServerResponse.successData(modelConfigService.listAffectedAgents(id));
    }

    /**
     * 新增模型接入配置。
     *
     * @param dto 保存请求
     * @return 新配置 ID
     */
    @Operation(summary = "新增模型接入配置", description = AgentPermissionConstant.MODEL_CONFIG_EDIT)
    @Log("新增模型接入配置")
    @PostMapping("/create")
    @RequirePermission(AgentPermissionConstant.MODEL_CONFIG_EDIT)
    public ServerResponse<Long> create(@Valid @RequestBody AgentModelConfigSaveDTO dto) {
        return ServerResponse.successData(modelConfigService.createModelConfig(dto));
    }

    /**
     * 修改模型接入配置。
     *
     * <p>API Key 留空表示保持原值。
     *
     * @param id 配置 ID
     * @param dto 保存请求
     * @return 操作结果
     */
    @Operation(summary = "修改模型接入配置", description = AgentPermissionConstant.MODEL_CONFIG_EDIT)
    @Log("修改模型接入配置")
    @PostMapping("/update/{id}")
    @RequirePermission(AgentPermissionConstant.MODEL_CONFIG_EDIT)
    public ServerResponse<Void> update(
            @PathVariable Long id, @Valid @RequestBody AgentModelConfigSaveDTO dto) {
        modelConfigService.updateModelConfig(id, dto);
        return ServerResponse.successMsg("修改成功");
    }

    /**
     * 发布或停用模型接入配置。
     *
     * @param id 配置 ID
     * @param dto 目标状态
     * @return 操作结果
     */
    @Operation(summary = "修改模型接入配置状态", description = AgentPermissionConstant.MODEL_CONFIG_PUBLISH)
    @Log("修改模型接入配置状态")
    @PostMapping("/status/{id}")
    @RequirePermission(AgentPermissionConstant.MODEL_CONFIG_PUBLISH)
    public ServerResponse<Void> status(
            @PathVariable Long id, @Valid @RequestBody AgentModelConfigStatusDTO dto) {
        modelConfigService.changeStatus(id, dto.getStatus());
        return ServerResponse.successMsg("操作成功");
    }

    /**
     * 测试模型连接。
     *
     * @param id 配置 ID
     * @param dto 测试模型
     * @return 本次测试结果
     */
    @Operation(summary = "测试模型连接", description = AgentPermissionConstant.MODEL_CONFIG_EDIT)
    @Log("测试模型连接")
    @PostMapping("/test/{id}")
    @RequirePermission(AgentPermissionConstant.MODEL_CONFIG_EDIT)
    public ServerResponse<AgentModelTestResultVO> test(
            @PathVariable Long id, @Valid @RequestBody AgentModelTestDTO dto) {
        return ServerResponse.successData(
                modelConfigService.testConnection(id, dto.getModelName()));
    }

    /**
     * 分页查询模型连接测试记录。
     *
     * @param query 查询条件
     * @return 分页结果
     */
    @Operation(summary = "分页查询模型连接测试记录", description = AgentPermissionConstant.MODEL_CONFIG_VIEW)
    @GetMapping("/test-record/page")
    @RequirePermission(AgentPermissionConstant.MODEL_CONFIG_VIEW)
    public ServerResponse<IPage<AgentModelTestVO>> testRecords(
            @ParameterObject @Validated AgentModelTestQueryDTO query) {
        return ServerResponse.successData(
                modelConfigService.pageTestRecords(query)
                        .convert(AgentModelTestVO::from));
    }

    /**
     * 删除未被 Agent 版本引用的模型接入配置。
     *
     * @param id 配置 ID
     * @return 操作结果
     */
    @Operation(summary = "删除模型接入配置", description = AgentPermissionConstant.MODEL_CONFIG_EDIT)
    @Log("删除模型接入配置")
    @PostMapping("/delete/{id}")
    @RequirePermission(AgentPermissionConstant.MODEL_CONFIG_EDIT)
    public ServerResponse<Void> delete(@PathVariable Long id) {
        modelConfigService.deleteModelConfig(id);
        return ServerResponse.successMsg("删除成功");
    }
}
