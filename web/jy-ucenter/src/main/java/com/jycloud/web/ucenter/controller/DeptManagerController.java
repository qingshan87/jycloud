package com.jycloud.web.ucenter.controller;

import com.jycloud.api.user.constant.DeptManagerTypeEnum;
import com.jycloud.api.user.dto.DeptManagerDTO;
import com.jycloud.api.user.entity.DeptManager;
import com.jycloud.service.user.service.DeptManagerService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.permission.annotation.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 部门负责人管理接口。
 *
 * <p>负责人属于部门责任关系，不自动改变用户主部门，也不与数据范围配置混用。</p>
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/dept-manager")
@Tag(name = "[系统接口]-部门负责人管理")
public class DeptManagerController {

    private static final String PERM_PREFIX = ServiceConstant.UCENTER_NAME + ":dept:";

    private final DeptManagerService deptManagerService;

    @Operation(summary = "设置部门负责人", description = PERM_PREFIX + "update")
    @PostMapping("/set")
    @RequirePermission(PERM_PREFIX + "update")
    public ServerResponse<DeptManager> set(@Validated @RequestBody DeptManagerDTO dto) {
        return ServerResponse.successData(deptManagerService.setManager(
                dto.getDeptId(),
                dto.getUserId(),
                DeptManagerTypeEnum.of(dto.getManagerType()),
                dto.getStatus()));
    }

    @Operation(summary = "查询部门有效负责人")
    @GetMapping("/list")
    public ServerResponse<List<DeptManager>> list(@RequestParam Long deptId) {
        return ServerResponse.successData(
                deptManagerService.listActiveManagers(deptId, UserContext.getTenantId()));
    }
}
