package com.jycloud.api.user.client.fallback;

import com.jycloud.api.user.client.IMenuClient;
import com.jycloud.api.user.vo.MenuVO;
import com.jycloud.tool.common.api.ServerResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.List;

/**
 * 用户菜单查询失败兜底，失败时返回空菜单。
 */
@Slf4j
@RequiredArgsConstructor
public class MenuClientFallback implements IMenuClient {

    private final IMenuClient delegate;

    @Override
    public ServerResponse<List<MenuVO>> getUserMenus(String userId, String tenantId) {
        try {
            return delegate.getUserMenus(userId, tenantId);
        } catch (Exception e) {
            log.error("查询用户菜单失败, userId={}, tenantId={}", userId, tenantId, e);
            return ServerResponse.successData(List.of());
        }
    }

    @Override
    public ServerResponse<List<MenuVO>> getUserMenuTree(String userId, String tenantId, String clientId) {
        try {
            return delegate.getUserMenuTree(userId, tenantId, clientId);
        } catch (Exception e) {
            log.error("查询用户菜单树失败, userId={}, tenantId={}, clientId={}",
                    userId, tenantId, clientId, e);
            return ServerResponse.successData(List.of());
        }
    }

    @Override
    public ServerResponse<List<Long>> getUserMenuIds(String userId, String tenantId) {
        try {
            return delegate.getUserMenuIds(userId, tenantId);
        } catch (Exception e) {
            log.error("查询用户菜单ID失败, userId={}, tenantId={}", userId, tenantId, e);
            return ServerResponse.successData(List.of());
        }
    }
}
