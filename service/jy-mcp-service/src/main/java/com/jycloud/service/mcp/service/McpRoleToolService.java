package com.jycloud.service.mcp.service;

import com.baomidou.mybatisplus.spring.service.IService;
import com.jycloud.api.mcp.dto.McpRoleToolSaveDTO;
import com.jycloud.api.mcp.entity.McpRoleTool;

import java.util.Collection;
import java.util.Set;

/**
 * <p>
 * MCP 角色工具授权服务类
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
public interface McpRoleToolService extends IService<McpRoleTool> {

    /**
     * 保存角色工具授权
     *
     * @param dto 授权请求
     */
    void saveRoleTools(McpRoleToolSaveDTO dto);

    /**
     * 查询角色已绑定的工具 ID
     *
     * @param roleIds 角色 ID 集合
     * @return 工具 ID 集合
     */
    Set<Long> listToolIdsByRoleIds(Collection<Long> roleIds);

    /**
     * 查询租户管理员可分配的最大工具集
     *
     * @param tenantId 租户 ID
     * @return 工具 ID 集合
     */
    Set<Long> listTenantMaxToolIds(String tenantId);

    /**
     * 查询用户最终可调用工具集
     *
     * @param userId   用户 ID
     * @param tenantId 租户 ID
     * @return 工具 ID 集合
     */
    Set<Long> listAccessibleToolIds(Long userId, String tenantId);

    /**
     * 查询当前用户可分配给普通角色的工具集
     *
     * @param userId   用户 ID
     * @param tenantId 租户 ID
     * @return 工具 ID 集合
     */
    Set<Long> listAssignableToolIds(Long userId, String tenantId);
}
