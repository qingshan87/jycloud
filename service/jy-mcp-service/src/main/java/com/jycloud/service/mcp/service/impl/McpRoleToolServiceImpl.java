package com.jycloud.service.mcp.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.spring.service.impl.ServiceImpl;
import com.jycloud.api.mcp.dto.McpRoleToolSaveDTO;
import com.jycloud.api.mcp.entity.McpRoleTool;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.api.user.client.IUserShiroClient;
import com.jycloud.service.mcp.event.McpPermissionChangedEvent;
import com.jycloud.service.mcp.repository.mapper.McpRoleToolMapper;
import com.jycloud.service.mcp.service.McpRoleToolService;
import com.jycloud.service.mcp.service.McpToolService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * <p>
 * MCP 角色工具授权服务实现类
 * </p>
 *
 * @author jycloud
 * @since 2026-10-28
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class McpRoleToolServiceImpl extends ServiceImpl<McpRoleToolMapper, McpRoleTool>
        implements McpRoleToolService {

    private final McpToolService toolService;
    private final IUserShiroClient userShiroClient;
    private final ApplicationEventPublisher eventPublisher;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveRoleTools(McpRoleToolSaveDTO dto) {
        if (dto == null || dto.getRoleId() == null) {
            throw new SysException("roleId 不能为空");
        }
        Long callerUserId = currentUserIdOrThrow();
        String callerTenantId = UserContext.getTenantId();
        if (StringUtils.isBlank(callerTenantId)) {
            throw new SysException("当前租户上下文缺失");
        }
        boolean superAdmin = loadRoleNames(callerUserId, callerTenantId).contains("super_admin");
        String tenantId = superAdmin
                ? StringUtils.defaultIfBlank(dto.getTenantId(), callerTenantId)
                : callerTenantId;
        if (StringUtils.isBlank(tenantId)) {
            throw new SysException("tenantId 不能为空");
        }
        if (!loadTenantRoleIds(tenantId).contains(dto.getRoleId())) {
            throw new SysException("角色不存在、已停用或不属于当前租户");
        }

        Set<Long> requested = dto.getToolIds() == null ? Set.of() : dto.getToolIds().stream()
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Long> enabledToolIds = toolService.listEnabledByIds(requested).stream()
                .map(McpTool::getId)
                .collect(Collectors.toSet());
        if (enabledToolIds.size() != requested.size()) {
            throw new SysException("包含不存在或已停用的工具");
        }

        Set<Long> adminRoleIds = loadAdminRoleIds(tenantId);
        boolean adminRole = adminRoleIds.contains(dto.getRoleId());
        if (adminRole) {
            if (!superAdmin) {
                throw new SysException("管理员角色的工具上限仅允许平台超级管理员维护");
            }
        } else {
            Set<Long> tenantMax = listToolIdsByRoleIds(adminRoleIds);
            if (!tenantMax.containsAll(requested)) {
                throw new SysException("普通角色只能绑定租户管理员已授权的工具");
            }
        }

        List<McpRoleTool> existing = this.list(new LambdaQueryWrapper<McpRoleTool>()
                .eq(McpRoleTool::getTenantId, tenantId)
                .eq(McpRoleTool::getRoleId, dto.getRoleId()));
        Set<Long> existingToolIds = existing.stream().map(McpRoleTool::getToolId).collect(Collectors.toSet());
        Long deleteUid = currentUserId();
        for (McpRoleTool relation : existing) {
            if (!requested.contains(relation.getToolId())) {
                this.baseMapper.deleteById(relation.getId(), deleteUid);
            }
        }
        for (Long toolId : requested) {
            if (existingToolIds.contains(toolId)) {
                continue;
            }
            McpRoleTool relation = new McpRoleTool();
            relation.setTenantId(tenantId);
            relation.setRoleId(dto.getRoleId());
            relation.setToolId(toolId);
            this.save(relation);
        }
        eventPublisher.publishEvent(new McpPermissionChangedEvent(tenantId));
    }

    @Override
    public Set<Long> listToolIdsByRoleIds(Collection<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            return Set.of();
        }
        return this.list(new LambdaQueryWrapper<McpRoleTool>()
                        .in(McpRoleTool::getRoleId, roleIds))
                .stream()
                .map(McpRoleTool::getToolId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
    }

    @Override
    public Set<Long> listTenantMaxToolIds(String tenantId) {
        Set<Long> adminRoleIds = loadAdminRoleIds(tenantId);
        Set<Long> boundToolIds = listToolIdsByRoleIds(adminRoleIds);
        return toolService.listEnabledByIds(boundToolIds).stream()
                .map(McpTool::getId)
                .collect(Collectors.toCollection(HashSet::new));
    }

    @Override
    public Set<Long> listAccessibleToolIds(Long userId, String tenantId) {
        if (userId == null || StringUtils.isBlank(tenantId)) {
            return Set.of();
        }
        Set<Long> userRoleIds = loadRoleIds(userId, tenantId);
        Set<Long> tenantMax = listTenantMaxToolIds(tenantId);
        if (userRoleIds.isEmpty() || tenantMax.isEmpty()) {
            return Set.of();
        }
        Set<Long> roleToolIds = listToolIdsByRoleIds(userRoleIds);
        roleToolIds.retainAll(tenantMax);
        return toolService.listEnabledByIds(roleToolIds).stream()
                .map(McpTool::getId)
                .collect(Collectors.toCollection(HashSet::new));
    }

    @Override
    public Set<Long> listAssignableToolIds(Long userId, String tenantId) {
        if (userId == null || StringUtils.isBlank(tenantId)) {
            return Set.of();
        }
        if (loadRoleNames(userId, tenantId).contains("super_admin")) {
            return toolService.listEnabled().stream()
                    .map(McpTool::getId)
                    .collect(Collectors.toSet());
        }
        return listTenantMaxToolIds(tenantId);
    }

    private Set<Long> loadRoleIds(Long userId, String tenantId) {
        try {
            ServerResponse<Set<Long>> response = userShiroClient.getRoleIds(String.valueOf(userId), tenantId);
            return isSuccess(response) && response.getData() != null ? response.getData() : Set.of();
        } catch (Exception e) {
            log.warn("【MCP授权】查询用户角色失败, userId={}, tenantId={}", userId, tenantId, e);
            return Set.of();
        }
    }

    private Set<String> loadRoleNames(Long userId, String tenantId) {
        try {
            ServerResponse<Set<String>> response =
                    userShiroClient.getRoles(String.valueOf(userId), tenantId);
            return isSuccess(response) && response.getData() != null ? response.getData() : Set.of();
        } catch (Exception e) {
            log.warn("【MCP授权】查询用户角色名失败, userId={}, tenantId={}", userId, tenantId, e);
            return Set.of();
        }
    }

    private Set<Long> loadAdminRoleIds(String tenantId) {
        if (StringUtils.isBlank(tenantId)) {
            return Set.of();
        }
        try {
            ServerResponse<Set<Long>> response = userShiroClient.getAdminRoleIds(tenantId);
            return isSuccess(response) && response.getData() != null ? response.getData() : Set.of();
        } catch (Exception e) {
            log.warn("【MCP授权】查询租户管理员角色失败, tenantId={}", tenantId, e);
            return Set.of();
        }
    }

    private Set<Long> loadTenantRoleIds(String tenantId) {
        try {
            ServerResponse<Set<Long>> response = userShiroClient.getTenantRoleIds(tenantId);
            return isSuccess(response) && response.getData() != null ? response.getData() : Set.of();
        } catch (Exception e) {
            log.warn("【MCP授权】查询租户角色失败, tenantId={}", tenantId, e);
            return Set.of();
        }
    }

    private boolean isSuccess(ServerResponse<?> response) {
        return response != null && response.getCode() == 200;
    }

    private Long currentUserId() {
        String userId = UserContext.getUserId();
        return StringUtils.isBlank(userId) ? null : Long.valueOf(userId);
    }

    private Long currentUserIdOrThrow() {
        Long userId = currentUserId();
        if (userId == null) {
            throw new SysException("当前用户上下文缺失");
        }
        return userId;
    }
}
