package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentVersionToolItemDTO;
import com.jycloud.api.agent.dto.AgentVersionToolSaveDTO;
import com.jycloud.api.agent.entity.AgentDefinition;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.entity.AgentVersionTool;
import com.jycloud.api.mcp.client.IMcpToolClient;
import com.jycloud.api.mcp.vo.McpToolOptionVO;
import com.jycloud.service.agent.repository.mapper.AgentDefinitionMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionToolMapper;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Agent 版本工具绑定规则测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentVersionToolServiceImplTest {

    private static final Long AGENT_ID = 2001L;
    private static final Long VERSION_ID = 3001L;
    private static final Long TOOL_ID = 4001L;

    @Mock
    private AgentVersionToolMapper toolMapper;
    @Mock
    private AgentVersionMapper versionMapper;
    @Mock
    private AgentDefinitionMapper definitionMapper;
    @Mock
    private IMcpToolClient mcpToolClient;

    private AgentVersionToolServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentVersionTool.class);
        service = new AgentVersionToolServiceImpl(versionMapper, definitionMapper, mcpToolClient);
        ReflectionTestUtils.setField(service, "baseMapper", toolMapper);

        LoginVal login = new LoginVal();
        login.setUserId("9");
        login.setTenantId("000001");
        UserContext.set(login);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldSaveAuthoritativeToolSnapshot() {
        when(versionMapper.selectById(VERSION_ID)).thenReturn(draftVersion());
        when(definitionMapper.selectByIdForUpdate(AGENT_ID)).thenReturn(new AgentDefinition());
        when(versionMapper.selectByIdForUpdate(VERSION_ID)).thenReturn(draftVersion());
        when(mcpToolClient.listAccessibleTools()).thenReturn(ServerResponse.successData(List.of(tool())));
        when(toolMapper.insert(any(AgentVersionTool.class))).thenReturn(1);

        service.saveBindings(saveDTO());

        ArgumentCaptor<AgentVersionTool> captor =
                ArgumentCaptor.forClass(AgentVersionTool.class);
        verify(toolMapper).deleteByVersionId(VERSION_ID, 9L);
        verify(toolMapper).insert(captor.capture());
        AgentVersionTool saved = captor.getValue();
        assertThat(saved.getToolCode()).isEqualTo("order_query");
        assertThat(saved.getToolName()).isEqualTo("订单查询");
        assertThat(saved.getExecutionMode()).isEqualTo(AgentConstant.AGENT_TOOL_EXECUTION_CONFIRM);
    }

    @Test
    void shouldRejectDuplicateToolsBeforeReplacingBindings() {
        when(versionMapper.selectById(VERSION_ID)).thenReturn(draftVersion());
        when(definitionMapper.selectByIdForUpdate(AGENT_ID)).thenReturn(new AgentDefinition());
        when(versionMapper.selectByIdForUpdate(VERSION_ID)).thenReturn(draftVersion());
        when(mcpToolClient.listAccessibleTools()).thenReturn(ServerResponse.successData(List.of(tool())));
        AgentVersionToolSaveDTO dto = saveDTO();
        dto.setTools(List.of(dto.getTools().get(0), dto.getTools().get(0)));

        assertThatThrownBy(() -> service.saveBindings(dto))
                .isInstanceOf(SysException.class)
                .hasMessageContaining("工具重复绑定");

        verify(toolMapper, never()).deleteByVersionId(any(), any());
    }

    @Test
    void shouldRejectPublishingBindingNoLongerAccessible() {
        AgentVersionTool binding = new AgentVersionTool();
        binding.setAgentVersionId(VERSION_ID);
        binding.setToolId(TOOL_ID);
        binding.setToolCode("order_query");
        when(toolMapper.selectList(any())).thenReturn(List.of(binding));
        when(mcpToolClient.listAccessibleTools()).thenReturn(ServerResponse.successData(List.of()));

        assertThatThrownBy(() -> service.validateBindingsForPublish(VERSION_ID))
                .isInstanceOf(SysException.class)
                .hasMessageContaining("不可用");
    }

    private AgentVersion draftVersion() {
        AgentVersion version = new AgentVersion();
        version.setId(VERSION_ID);
        version.setAgentId(AGENT_ID);
        version.setStatus(AgentConstant.AGENT_VERSION_STATUS_DRAFT);
        return version;
    }

    private McpToolOptionVO tool() {
        McpToolOptionVO tool = new McpToolOptionVO();
        tool.setId(TOOL_ID);
        tool.setToolCode("order_query");
        tool.setToolName("订单查询");
        tool.setDescription("按订单编号查询订单");
        return tool;
    }

    private AgentVersionToolSaveDTO saveDTO() {
        AgentVersionToolItemDTO item = new AgentVersionToolItemDTO();
        item.setToolSource(AgentConstant.AGENT_TOOL_SOURCE_MCP);
        item.setToolId(TOOL_ID);
        item.setToolCode("order_query");
        item.setExecutionMode(AgentConstant.AGENT_TOOL_EXECUTION_CONFIRM);

        AgentVersionToolSaveDTO dto = new AgentVersionToolSaveDTO();
        dto.setVersionId(VERSION_ID);
        dto.setTools(List.of(item));
        return dto;
    }
}
