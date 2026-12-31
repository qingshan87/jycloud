package com.jycloud.web.mcp.runtime.security;

import com.jycloud.api.mcp.entity.McpTool;
import com.jycloud.service.mcp.config.McpProperties;
import com.jycloud.service.mcp.event.McpToolChangedEvent;
import com.jycloud.service.mcp.service.McpRoleToolService;
import com.jycloud.service.mcp.service.McpToolService;
import com.jycloud.tool.common.context.LoginVal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Duration;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * MCP 角色工具授权缓存测试。
 */
@ExtendWith(MockitoExtension.class)
class McpRoleToolAuthorizerTest {

    @Mock
    private McpRoleToolService roleToolService;
    @Mock
    private McpToolService toolService;

    @Test
    void shouldClearPermissionCacheWhenToolChanges() {
        McpProperties properties = new McpProperties();
        properties.setPermissionCacheTtl(Duration.ofMinutes(5));
        McpRoleToolAuthorizer authorizer = new McpRoleToolAuthorizer(
                roleToolService, toolService, properties);
        LoginVal caller = new LoginVal();
        caller.setTenantId("000001");
        caller.setUserId("9");
        McpTool tool = new McpTool();
        tool.setToolCode("jy_user_apps");
        when(roleToolService.listAccessibleToolIds(9L, "000001"))
                .thenReturn(Set.of(1001L));
        when(toolService.listEnabledByIds(Set.of(1001L)))
                .thenReturn(List.of(), List.of(tool));

        assertThat(authorizer.authorizedTools(caller, Set.of("jy_user_apps")))
                .isEmpty();

        authorizer.onToolChanged(new McpToolChangedEvent(1001L));

        assertThat(authorizer.authorizedTools(caller, Set.of("jy_user_apps")))
                .containsExactly("jy_user_apps");
    }
}
