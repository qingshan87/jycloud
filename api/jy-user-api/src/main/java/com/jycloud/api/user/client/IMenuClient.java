package com.jycloud.api.user.client;

import com.jycloud.api.user.vo.MenuVO;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.constant.ServiceConstant;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

import java.util.List;

/**
 * 用户菜单服务客户端。
 */
@Tag(name = "[Client内部接口]-用户菜单服务客户端", description = "供业务系统查询用户菜单")
@HttpExchange(url = IMenuClient.API_PREFIX, accept = "application/json")
public interface IMenuClient {

    String API_PREFIX = ServiceConstant.CLIENT_PATH_PREFIX + "/user-authority";

    @Operation(summary = "获取用户所用菜单列表")
    @GetExchange("/menus")
    ServerResponse<List<MenuVO>> getUserMenus(@RequestParam("userId") String userId,
                                              @RequestParam("tenantId") String tenantId);

    @Operation(summary = "获取用户应用下菜单树")
    @GetExchange("/menu-tree")
    ServerResponse<List<MenuVO>> getUserMenuTree(@RequestParam("userId") String userId,
                                                 @RequestParam("tenantId") String tenantId,
                                                 @RequestParam("clientId") String clientId);

    @Operation(summary = "获取用户菜单ID集合")
    @GetExchange("/menu-ids")
    ServerResponse<List<Long>> getUserMenuIds(@RequestParam("userId") String userId,
                                              @RequestParam("tenantId") String tenantId);
}
