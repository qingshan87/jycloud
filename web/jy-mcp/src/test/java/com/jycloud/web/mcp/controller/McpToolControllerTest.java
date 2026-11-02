package com.jycloud.web.mcp.controller;

import com.jycloud.service.mcp.service.McpRoleToolService;
import com.jycloud.service.mcp.service.McpToolService;
import com.jycloud.web.mcp.catalog.McpServiceApiCatalog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class McpToolControllerTest {

    @Mock
    private McpToolService toolService;
    @Mock
    private McpRoleToolService roleToolService;
    @Mock
    private DiscoveryClient discoveryClient;
    @Mock
    private McpServiceApiCatalog serviceApiCatalog;

    @Test
    void shouldReturnDistinctSortedTargetServices() {
        when(discoveryClient.getServices()).thenReturn(List.of("jy-user", " jy-setting ", "jy-user", ""));
        McpToolController controller =
                new McpToolController(toolService, roleToolService, discoveryClient, serviceApiCatalog);

        assertEquals(List.of("jy-setting", "jy-user"), controller.targetServices().getData());
    }

    @Test
    void shouldReturnEmptyTargetServicesWhenDiscoveryFails() {
        when(discoveryClient.getServices()).thenThrow(new IllegalStateException("nacos unavailable"));
        McpToolController controller =
                new McpToolController(toolService, roleToolService, discoveryClient, serviceApiCatalog);

        assertEquals(List.of(), controller.targetServices().getData());
    }
}
