package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentDefinitionSaveDTO;
import com.jycloud.api.agent.entity.AgentDefinition;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.vo.AgentDefinitionVO;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.api.user.handler.TableFieldHandlerService;
import com.jycloud.service.agent.repository.mapper.AgentDefinitionMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.service.AgentVersionToolService;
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
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Agent 定义服务规则测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentDefinitionServiceImplTest {

    private static final String TENANT_ID = "000001";
    private static final Long AGENT_ID = 2001L;

    @Mock
    private AgentDefinitionMapper definitionMapper;
    @Mock
    private AgentVersionMapper versionMapper;
    @Mock
    private TableFieldHandlerService tableFieldHandlerService;
    @Mock
    private AgentVersionToolService versionToolService;

    private AgentDefinitionServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentDefinition.class);
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentVersion.class);
        service = new AgentDefinitionServiceImpl(versionMapper, tableFieldHandlerService, versionToolService);
        ReflectionTestUtils.setField(service, "baseMapper", definitionMapper);

        LoginVal login = new LoginVal();
        login.setUserId("9");
        login.setTenantId(TENANT_ID);
        UserContext.set(login);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldCreateDraftOwnedByCurrentUser() {
        when(definitionMapper.insert(any(AgentDefinition.class))).thenAnswer(invocation -> {
            AgentDefinition entity = invocation.getArgument(0);
            entity.setId(AGENT_ID);
            return 1;
        });

        Long result = service.createDefinition(saveDTO());

        assertThat(result).isEqualTo(AGENT_ID);
        ArgumentCaptor<AgentDefinition> captor =
                ArgumentCaptor.forClass(AgentDefinition.class);
        verify(definitionMapper).insert(captor.capture());
        AgentDefinition saved = captor.getValue();
        assertThat(saved.getOwnerUserId()).isEqualTo(9L);
        assertThat(saved.getTenantId()).isNull();
        assertThat(saved.getStatus()).isEqualTo(AgentConstant.AGENT_STATUS_DRAFT);
    }

    @Test
    void shouldRejectUpdatingPublishedDefinition() {
        AgentDefinition existing = definition(AgentConstant.AGENT_STATUS_PUBLISHED);
        when(definitionMapper.selectById(AGENT_ID)).thenReturn(existing);

        assertThatThrownBy(() -> service.updateDefinition(AGENT_ID, saveDTO()))
                .isInstanceOf(SysException.class)
                .hasMessageContaining("已发布或已停用");

        verify(definitionMapper, never()).updateById(any(AgentDefinition.class));
    }

    @Test
    void shouldRejectDeletingDefinitionWithPublishedVersions() {
        AgentDefinition existing = definition(AgentConstant.AGENT_STATUS_DRAFT);
        when(definitionMapper.selectById(AGENT_ID)).thenReturn(existing);
        when(versionMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteDefinition(AGENT_ID))
                .isInstanceOf(SysException.class)
                .hasMessageContaining("不能删除");

        verify(definitionMapper, never()).deleteById(any(), any());
    }

    @Test
    void shouldFillOwnerUserNameWhenPaging() throws Exception {
        AgentDefinition definition = definition(AgentConstant.AGENT_STATUS_DRAFT);
        Page<AgentDefinition> entityPage = new Page<>(1, 10);
        entityPage.setRecords(List.of(definition));
        entityPage.setTotal(1);
        when(definitionMapper.selectPage(
                any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(entityPage);
        when(versionMapper.selectList(any())).thenReturn(List.of());
        doAnswer(invocation -> {
            List<AgentDefinitionVO> records = invocation.getArgument(0);
            records.getFirst().setOwnerUserName("张三");
            return null;
        }).when(tableFieldHandlerService)
                .handleData(anyList(), any(TableFieldMapDto[].class));

        IPage<AgentDefinitionVO> result =
                service.pageByCondition(new com.jycloud.api.agent.dto.AgentDefinitionQueryDTO());

        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().getFirst().getOwnerUserName()).isEqualTo("张三");
    }

    private AgentDefinition definition(Integer status) {
        AgentDefinition definition = new AgentDefinition();
        definition.setId(AGENT_ID);
        definition.setTenantId(TENANT_ID);
        definition.setAgentCode("sales-assistant");
        definition.setAgentName("销售助手");
        definition.setStatus(status);
        return definition;
    }

    private AgentDefinitionSaveDTO saveDTO() {
        AgentDefinitionSaveDTO dto = new AgentDefinitionSaveDTO();
        dto.setAgentCode("sales-assistant");
        dto.setAgentName("销售助手");
        dto.setDescription("面向销售团队");
        dto.setAccessMode(AgentConstant.AGENT_ACCESS_MODE_GRANTED);
        dto.setSort(10);
        return dto;
    }
}
