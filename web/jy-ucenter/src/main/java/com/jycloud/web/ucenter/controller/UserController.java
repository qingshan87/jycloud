package com.jycloud.web.ucenter.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.log.annotation.Log;
import com.jycloud.api.user.dto.PasswordDTO;
import com.jycloud.api.user.dto.UserDTO;
import com.jycloud.api.user.dto.UserQueryDTO;
import com.jycloud.api.user.entity.User;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.service.user.assemble.UserDetailAssembleService;
import com.jycloud.service.user.service.UserService;
import com.jycloud.service.user.service.UserTenantService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.base.ValidationGroups;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.util.DtoEntityUtil;
import com.jycloud.tool.permission.annotation.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户管理 Controller
 *
 * @author jycloud
 * @since 2026-07-23
 */
@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/user")
@Tag(name = "[系统接口]-用户管理", description = "用户相关接口")
public class UserController {

    private static final String PERM_PREFIX = ServiceConstant.UCENTER_NAME + ":user:";

    private final UserService userService;
    private final UserTenantService userTenantService;
    private final UserDetailAssembleService userDetailAssembleService;

    @Operation(summary = "条件分页查询用户列表")
    @GetMapping("/page")
    public ServerResponse<IPage<UserVO>> page(@ParameterObject @Validated UserQueryDTO dto) {
        String tenantId = UserContext.getTenantId();
        IPage<UserVO> page = userService.pageByTenantId(dto, tenantId);
        return ServerResponse.successData(page);
    }

    @Operation(summary = "新增用户", description = PERM_PREFIX + "create")
    @Log("新增用户")
    @PostMapping("/create")
    @RequirePermission(PERM_PREFIX + "create")
    public ServerResponse<UserVO> create(@Validated(ValidationGroups.Insert.class) @RequestBody UserDTO dto) {
        User user = DtoEntityUtil.trans(dto, User.class);
        User result = userService.create(user);
        UserVO vo = DtoEntityUtil.trans(result, UserVO.class);
        return ServerResponse.successData(vo);
    }

    @Operation(summary = "修改用户", description = PERM_PREFIX + "update")
    @Log("修改用户")
    @PostMapping("/update")
    @RequirePermission(PERM_PREFIX + "update")
    public ServerResponse<UserVO> update(@Validated(ValidationGroups.Update.class) @RequestBody UserDTO dto) {
        User user = DtoEntityUtil.trans(dto, User.class);
        User result = userService.update(user);
        UserVO vo = DtoEntityUtil.trans(result, UserVO.class);
        return ServerResponse.successData(vo);
    }

    @Operation(summary = "根据ID查询用户")
    @GetMapping("/{userId}")
    public ServerResponse<UserVO> getById(@PathVariable Long userId) {
        User user = userService.getUserById(userId);
        if (user == null) {
            return ServerResponse.errorMsg("用户不存在");
        }
        UserVO vo = DtoEntityUtil.trans(user, UserVO.class);
        String tenantId = UserContext.getTenantId();
        userDetailAssembleService.fillAssociations(List.of(vo), tenantId);
        return ServerResponse.successData(vo);
    }

    @Operation(summary = "重置密码", description = PERM_PREFIX + "resetPassword")
    @Log("重置用户密码")
    @Parameter(name = "userIds", description = "用户ID集合，多个用英文逗号分隔", required = true)
    @PostMapping("/password/reset")
    @RequirePermission(PERM_PREFIX + "resetPassword")
    public ServerResponse resetPassword(@RequestParam("userIds") List<Long> userIds) {
        userService.resetPassword(userIds);
        return ServerResponse.successMsg("重置密码成功");
    }

    @Operation(summary = "更新用户名", description = PERM_PREFIX + "updateUsername")
    @Log("更新用户名")
    @PostMapping("/username/update")
    @RequirePermission(PERM_PREFIX + "updateUsername")
    public ServerResponse<Void> updateUsername(@RequestParam Long userId, @RequestParam String username) {
        userService.updateUsername(userId, username);
        return ServerResponse.successMsg("修改成功");
    }

}
