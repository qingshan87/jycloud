package com.jycloud.web.mcp.runtime.security;

import com.jycloud.service.mcp.config.McpProperties;
import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.service.mcp.event.McpPermissionChangedEvent;
import com.jycloud.service.mcp.event.McpToolChangedEvent;
import com.jycloud.service.mcp.service.McpRoleToolService;
import com.jycloud.service.mcp.service.McpToolService;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.util.CommonUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 基于 JYCloud 用户角色和角色工具授权计算工具可见集合。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class McpRoleToolAuthorizer implements McpToolAuthorizer {

    private static final int MAX_CACHE_ENTRIES = 10_000;

    private final McpRoleToolService roleToolService;
    private final McpToolService toolService;
    private final McpProperties properties;
    private final Map<String, CachedTools> cache = new ConcurrentHashMap<>();

    @Override
    public Set<String> authorizedTools(LoginVal caller, Collection<String> toolNames) {
        if (caller == null || StringUtils.isBlank(caller.getUserId())
                || StringUtils.isBlank(caller.getTenantId()) || CollectionUtils.isEmpty(toolNames)) {
            return Set.of();
        }
        Set<String> granted = grantedToolCodes(caller);
        return toolNames.stream()
                .filter(StringUtils::isNotBlank)
                .filter(granted::contains)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private Set<String> grantedToolCodes(LoginVal caller) {
        String key = caller.getTenantId() + ':' + caller.getUserId();
        long now = System.currentTimeMillis();
        CachedTools cached = cache.get(key);
        if (cached != null && cached.expireAt() > now) {
            return cached.toolCodes();
        }
        try {
            Long userId = CommonUtil.stringToLong(caller.getUserId());
            Set<Long> toolIds = roleToolService.listAccessibleToolIds(userId, caller.getTenantId());
            Set<String> codes = toolService.listEnabledByIds(toolIds).stream()
                    .map(McpTool::getToolCode)
                    .filter(StringUtils::isNotBlank)
                    .collect(Collectors.toUnmodifiableSet());
            long ttl = properties.getPermissionCacheTtl() == null
                    ? 0 : properties.getPermissionCacheTtl().toMillis();
            if (ttl > 0) {
                if (cache.size() >= MAX_CACHE_ENTRIES) {
                    cache.clear();
                }
                cache.put(key, new CachedTools(codes, now + ttl));
            }
            return codes;
        } catch (Exception e) {
            log.error("【MCP授权】计算用户工具权限失败，按无权限处理, userId={}",
                    caller.getUserId(), e);
            return Set.of();
        }
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onPermissionChanged(McpPermissionChangedEvent event) {
        if (event == null || StringUtils.isBlank(event.tenantId())) {
            cache.clear();
            return;
        }
        String prefix = event.tenantId() + ':';
        cache.keySet().removeIf(key -> key.startsWith(prefix));
    }

    /**
     * 工具新增、编辑、启停或删除后清除授权缓存。
     *
     * <p>否则工具停用期间计算出的“无权限”结果会在重新启用后继续命中缓存，
     * 导致工具注册表已经恢复但用户仍然看不到该工具。</p>
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void onToolChanged(McpToolChangedEvent event) {
        cache.clear();
    }

    private record CachedTools(Set<String> toolCodes, long expireAt) {
    }
}
