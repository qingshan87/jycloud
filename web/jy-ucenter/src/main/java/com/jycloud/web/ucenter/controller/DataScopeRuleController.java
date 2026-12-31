package com.jycloud.web.ucenter.controller;

import com.jycloud.api.user.constant.DataScopeSubjectTypeEnum;
import com.jycloud.api.user.dto.DataScopeRuleDTO;
import com.jycloud.api.user.entity.DataScopeRule;
import com.jycloud.api.user.vo.EffectiveDataScopeVO;
import com.jycloud.service.user.service.DataScopeRuleService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.permission.annotation.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户或角色通用数据范围管理接口。
 *
 * <p>核心接口用于维护用户/角色规则并解析最终唯一有效范围；业务资源授权仍由各业务系统管理。</p>
 */
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/data-scope")
@Tag(name = "[系统接口]-通用数据范围")
public class DataScopeRuleController {

    private static final String PERM_PREFIX = ServiceConstant.UCENTER_NAME + ":data-scope:";

    private final DataScopeRuleService dataScopeRuleService;

    @Operation(summary = "设置用户或角色数据范围", description = PERM_PREFIX + "set")
    @PostMapping("/rule/set")
    @RequirePermission(PERM_PREFIX + "set")
    public ServerResponse<DataScopeRule> set(@Valid @RequestBody DataScopeRuleDTO dto) {
        return ServerResponse.successData(dataScopeRuleService.setRule(
                DataScopeSubjectTypeEnum.of(dto.getSubjectType()),
                dto.getSubjectId(), dto.getScopeType(), dto.getStatus()));
    }

    @Operation(summary = "查询用户或角色数据范围规则", description = PERM_PREFIX + "view")
    @GetMapping("/rule/get")
    @RequirePermission(PERM_PREFIX + "view")
    public ServerResponse<DataScopeRule> get(
            @RequestParam String subjectType, @RequestParam Long subjectId) {
        return ServerResponse.successData(dataScopeRuleService.getRule(
                UserContext.getTenantId(), DataScopeSubjectTypeEnum.of(subjectType), subjectId));
    }

    @Operation(summary = "解析当前用户有效数据范围")
    @GetMapping("/effective")
    public ServerResponse<EffectiveDataScopeVO> effective() {
        String userId = UserContext.getUserId();
        Long uid = userId == null ? null : Long.valueOf(userId);
        return ServerResponse.successData(
                dataScopeRuleService.resolveEffective(UserContext.getTenantId(), uid));
    }

    @Operation(summary = "解析指定用户有效数据范围", description = PERM_PREFIX + "view")
    @GetMapping("/effective/{userId}")
    @RequirePermission(PERM_PREFIX + "view")
    public ServerResponse<EffectiveDataScopeVO> effectiveByUser(@PathVariable Long userId) {
        return ServerResponse.successData(dataScopeRuleService.resolveEffective(
                UserContext.getTenantId(), userId));
    }
}
