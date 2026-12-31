package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentModelConfigQueryDTO;
import com.jycloud.api.agent.dto.AgentModelConfigSaveDTO;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentModelTest;
import com.jycloud.api.agent.vo.AgentModelConfigAffectedAgentVO;
import com.jycloud.api.agent.vo.AgentModelTestResultVO;
import com.jycloud.api.user.dto.TableFieldMapDto;
import com.jycloud.api.user.handler.TableFieldHandlerService;
import com.jycloud.service.agent.repository.mapper.AgentModelConfigMapper;
import com.jycloud.service.agent.repository.mapper.AgentModelTestMapper;
import com.jycloud.service.agent.support.AgentModelConnectionTester;
import com.jycloud.service.agent.support.AgentModelCredentialCipher;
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

import java.time.LocalDateTime;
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
 * 租户模型接入配置服务规则测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentModelConfigServiceImplTest {

    private static final String TENANT_ID = "000001";
    private static final Long MODEL_CONFIG_ID = 1001L;

    @Mock
    private AgentModelConfigMapper modelConfigMapper;
    @Mock
    private AgentModelTestMapper testRecordMapper;
    @Mock
    private AgentModelCredentialCipher credentialCipher;
    @Mock
    private AgentModelConnectionTester connectionTester;
    @Mock
    private TableFieldHandlerService tableFieldHandlerService;

    private AgentModelConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentModelConfig.class);
        service = new AgentModelConfigServiceImpl(
                credentialCipher, connectionTester, testRecordMapper, tableFieldHandlerService);
        ReflectionTestUtils.setField(service, "baseMapper", modelConfigMapper);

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
    void shouldKeepExistingCredentialWhenApiKeyIsBlank() {
        AgentModelConfig existing = modelConfig(AgentConstant.MODEL_CONFIG_STATUS_DRAFT);
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(existing);
        when(modelConfigMapper.updateById(any(AgentModelConfig.class))).thenReturn(1);

        AgentModelConfigSaveDTO dto = saveDTO();
        dto.setConfigName("新的配置名称");
        dto.setApiKey(" ");

        service.updateModelConfig(MODEL_CONFIG_ID, dto);

        ArgumentCaptor<AgentModelConfig> captor =
                ArgumentCaptor.forClass(AgentModelConfig.class);
        verify(modelConfigMapper).updateById(captor.capture());
        AgentModelConfig update = captor.getValue();
        assertThat(update.getCredentialCipher()).isNull();
        assertThat(update.getConfigName()).isEqualTo("新的配置名称");
        assertThat(update.getTenantId()).isNull();
        verify(credentialCipher, never()).encrypt(any(), any(), any());
    }

    @Test
    void shouldFillUserNamesWhenPaging() throws Exception {
        Page<AgentModelConfig> entityPage = new Page<>(1, 10);
        entityPage.setRecords(List.of(
                modelConfig(AgentConstant.MODEL_CONFIG_STATUS_DRAFT)));
        entityPage.setTotal(1);
        when(modelConfigMapper.selectPage(
                any(Page.class), any(LambdaQueryWrapper.class))).thenReturn(entityPage);
        doAnswer(invocation -> {
            List<AgentModelConfig> records = invocation.getArgument(0);
            records.getFirst().setCreateUserName("张三");
            records.getFirst().setUpdateUserName("李四");
            return null;
        }).when(tableFieldHandlerService)
                .handleData(anyList(), any(TableFieldMapDto[].class));

        IPage<AgentModelConfig> result =
                service.pageByCondition(new AgentModelConfigQueryDTO());

        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().getFirst().getCreateUserName()).isEqualTo("张三");
        assertThat(result.getRecords().getFirst().getUpdateUserName()).isEqualTo("李四");
    }

    @Test
    void shouldPublishDraftModelConfig() {
        AgentModelConfig existing = modelConfig(AgentConstant.MODEL_CONFIG_STATUS_DRAFT);
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(existing);
        when(modelConfigMapper.updateById(any(AgentModelConfig.class))).thenReturn(1);

        service.changeStatus(
                MODEL_CONFIG_ID, AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED);

        ArgumentCaptor<AgentModelConfig> captor =
                ArgumentCaptor.forClass(AgentModelConfig.class);
        verify(modelConfigMapper).updateById(captor.capture());
        assertThat(captor.getValue().getStatus())
                .isEqualTo(AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED);
    }

    @Test
    void shouldRejectDisablingDraftModelConfig() {
        AgentModelConfig existing = modelConfig(AgentConstant.MODEL_CONFIG_STATUS_DRAFT);
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(existing);

        assertThatThrownBy(() -> service.changeStatus(
                MODEL_CONFIG_ID, AgentConstant.MODEL_CONFIG_STATUS_DISABLED))
                .isInstanceOf(SysException.class)
                .hasMessage("草稿配置只能发布，不能直接停用");

        verify(modelConfigMapper, never()).updateById(any(AgentModelConfig.class));
    }

    @Test
    void shouldRejectDeletingReferencedModelConfig() {
        AgentModelConfig existing = modelConfig(AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED);
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(existing);
        when(modelConfigMapper.countAgentVersionReferences(MODEL_CONFIG_ID))
                .thenReturn(2L);

        assertThatThrownBy(() -> service.deleteModelConfig(MODEL_CONFIG_ID))
                .isInstanceOf(SysException.class)
                .hasMessageContaining("不能删除");

        verify(modelConfigMapper, never()).deleteById(any(), any());
    }

    @Test
    void shouldReturnAffectedAgentsWithinCurrentTenant() {
        AgentModelConfig existing = modelConfig(AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED);
        AgentModelConfigAffectedAgentVO affected = new AgentModelConfigAffectedAgentVO();
        affected.setAgentId(2001L);
        affected.setAgentName("销售助手");
        affected.setAgentVersionId(3001L);
        affected.setVersionNo(1);
        affected.setVersionStatus(1);
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(existing);
        when(modelConfigMapper.selectAffectedAgents(MODEL_CONFIG_ID))
                .thenReturn(List.of(affected));

        List<AgentModelConfigAffectedAgentVO> result =
                service.listAffectedAgents(MODEL_CONFIG_ID);

        assertThat(result).containsExactly(affected);
        verify(modelConfigMapper).selectAffectedAgents(MODEL_CONFIG_ID);
    }

    @Test
    void shouldRecordExpiredCredentialWithoutCallingModelService() {
        AgentModelConfig existing = modelConfig(AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED);
        existing.setCredentialExpiresAt(LocalDateTime.now().minusSeconds(1));
        when(modelConfigMapper.selectById(MODEL_CONFIG_ID)).thenReturn(existing);
        when(testRecordMapper.insert(any(AgentModelTest.class))).thenReturn(1);

        AgentModelTestResultVO result =
                service.testConnection(MODEL_CONFIG_ID, "qwen-max");

        assertThat(result.isSuccess()).isFalse();
        assertThat(result.getErrorCode()).isEqualTo("MODEL_CREDENTIAL_EXPIRED");
        verify(credentialCipher, never()).decrypt(any(), any(), any());
        verify(connectionTester, never()).test(any(), any(), any());

        ArgumentCaptor<AgentModelTest> captor =
                ArgumentCaptor.forClass(AgentModelTest.class);
        verify(testRecordMapper).insert(captor.capture());
        assertThat(captor.getValue().getTenantId()).isNull();
        assertThat(captor.getValue().getCreateUid()).isEqualTo(9L);
    }

    private AgentModelConfig modelConfig(Integer status) {
        AgentModelConfig entity = new AgentModelConfig();
        entity.setId(MODEL_CONFIG_ID);
        entity.setTenantId(TENANT_ID);
        entity.setConfigCode("qwen-prod");
        entity.setConfigName("千问生产环境");
        entity.setProtocol(AgentConstant.MODEL_PROTOCOL_OPENAI_COMPATIBLE);
        entity.setBaseUrl("https://model.example.com/v1");
        entity.setCredentialCipher("v1:encrypted-value");
        entity.setAllowedModels(List.of("qwen-max"));
        entity.setStatus(status);
        return entity;
    }

    private AgentModelConfigSaveDTO saveDTO() {
        AgentModelConfigSaveDTO dto = new AgentModelConfigSaveDTO();
        dto.setConfigCode("qwen-prod");
        dto.setConfigName("千问生产环境");
        dto.setProtocol(AgentConstant.MODEL_PROTOCOL_OPENAI_COMPATIBLE);
        dto.setBaseUrl("https://model.example.com/v1/");
        dto.setAllowedModels(List.of("qwen-max"));
        return dto;
    }
}
