package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentModelParamsDTO;
import com.jycloud.api.agent.dto.AgentRuntimeConfigDTO;
import com.jycloud.api.agent.dto.AgentVersionPublishDTO;
import com.jycloud.api.agent.dto.AgentVersionSaveDTO;
import com.jycloud.api.agent.entity.AgentDefinition;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.service.agent.repository.mapper.AgentDefinitionMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.service.AgentModelConfigService;
import com.jycloud.service.agent.service.AgentVersionToolService;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Agent 版本服务规则测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentVersionServiceImplTest {

    private static final String TENANT_ID = "000001";
    private static final Long AGENT_ID = 2001L;
    private static final Long VERSION_ID = 3001L;
    private static final Long MODEL_CONFIG_ID = 1001L;

    @Mock
    private AgentVersionMapper versionMapper;
    @Mock
    private AgentDefinitionMapper definitionMapper;
    @Mock
    private AgentModelConfigService modelConfigService;
    @Mock
    private AgentVersionToolService versionToolService;

    private AgentVersionServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentVersion.class);
        service = new AgentVersionServiceImpl(definitionMapper, modelConfigService, versionToolService);
        ReflectionTestUtils.setField(service, "baseMapper", versionMapper);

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
    void shouldCreateDraftWithHistoricalMaxVersionPlusOne() {
        when(definitionMapper.selectByIdForUpdate(AGENT_ID))
                .thenReturn(definition(AgentConstant.AGENT_STATUS_DRAFT));
        when(modelConfigService.getDetail(MODEL_CONFIG_ID)).thenReturn(publishedModelConfig());
        when(versionMapper.selectList(any())).thenReturn(List.of());
        when(versionMapper.selectMaxVersionNo(AGENT_ID)).thenReturn(4);
        when(versionMapper.insert(any(AgentVersion.class))).thenAnswer(invocation -> {
            AgentVersion entity = invocation.getArgument(0);
            entity.setId(VERSION_ID);
            return 1;
        });

        Long result = service.saveDraft(saveDTO());

        assertThat(result).isEqualTo(VERSION_ID);
        ArgumentCaptor<AgentVersion> captor = ArgumentCaptor.forClass(AgentVersion.class);
        verify(versionMapper).insert(captor.capture());
        AgentVersion saved = captor.getValue();
        assertThat(saved.getVersionNo()).isEqualTo(5);
        assertThat(saved.getStatus()).isEqualTo(AgentConstant.AGENT_VERSION_STATUS_DRAFT);
        assertThat(saved.getTenantId()).isNull();
    }

    @Test
    void shouldUpdateExistingDraftWithoutChangingVersionNo() {
        when(definitionMapper.selectByIdForUpdate(AGENT_ID))
                .thenReturn(definition(AgentConstant.AGENT_STATUS_PUBLISHED));
        when(modelConfigService.getDetail(MODEL_CONFIG_ID)).thenReturn(publishedModelConfig());
        AgentVersion draft = draftVersion();
        when(versionMapper.selectList(any())).thenReturn(List.of(draft));
        when(versionMapper.updateById(any(AgentVersion.class))).thenReturn(1);

        service.saveDraft(saveDTO());

        ArgumentCaptor<AgentVersion> captor = ArgumentCaptor.forClass(AgentVersion.class);
        verify(versionMapper).updateById(captor.capture());
        AgentVersion update = captor.getValue();
        assertThat(update.getId()).isEqualTo(VERSION_ID);
        assertThat(update.getVersionNo()).isEqualTo(3);
        assertThat(update.getTenantId()).isNull();
    }

    @Test
    void shouldAllowNewDraftForDisabledAgent() {
        when(definitionMapper.selectByIdForUpdate(AGENT_ID))
                .thenReturn(definition(AgentConstant.AGENT_STATUS_DISABLED));
        when(modelConfigService.getDetail(MODEL_CONFIG_ID)).thenReturn(publishedModelConfig());
        when(versionMapper.selectList(any())).thenReturn(List.of());
        when(versionMapper.selectMaxVersionNo(AGENT_ID)).thenReturn(2);
        when(versionMapper.insert(any(AgentVersion.class))).thenAnswer(invocation -> {
            AgentVersion entity = invocation.getArgument(0);
            entity.setId(VERSION_ID);
            return 1;
        });

        Long result = service.saveDraft(saveDTO());

        assertThat(result).isEqualTo(VERSION_ID);
        verify(versionMapper).insert(any(AgentVersion.class));
    }

    @Test
    void shouldDeleteOnlyCurrentDraft() {
        when(definitionMapper.selectByIdForUpdate(AGENT_ID))
                .thenReturn(definition(AgentConstant.AGENT_STATUS_PUBLISHED));
        when(versionMapper.selectList(any())).thenReturn(List.of(draftVersion()));
        when(versionMapper.deleteDraftsByAgentId(AGENT_ID, 9L)).thenReturn(1);

        service.deleteDraft(AGENT_ID);

        verify(versionMapper).deleteDraftsByAgentId(AGENT_ID, 9L);
    }

    @Test
    void shouldPublishDraftAndMovePreviousCurrentVersionToHistory() {
        when(definitionMapper.selectByIdForUpdate(AGENT_ID))
                .thenReturn(definition(AgentConstant.AGENT_STATUS_PUBLISHED));
        when(versionMapper.selectById(VERSION_ID)).thenReturn(draftVersion());
        when(versionMapper.selectByIdForUpdate(VERSION_ID))
                .thenReturn(draftVersion());
        when(modelConfigService.getDetail(MODEL_CONFIG_ID)).thenReturn(publishedModelConfig());
        when(versionMapper.update(isNull(), any(LambdaUpdateWrapper.class))).thenReturn(1);
        when(versionMapper.updateById(any(AgentVersion.class))).thenReturn(1);
        when(definitionMapper.updateById(any(AgentDefinition.class))).thenReturn(1);
        AgentVersionPublishDTO dto = new AgentVersionPublishDTO();
        dto.setVersionId(VERSION_ID);
        dto.setReleaseNote("首次发布");

        service.publish(dto);

        ArgumentCaptor<AgentVersion> versionCaptor = ArgumentCaptor.forClass(AgentVersion.class);
        verify(versionMapper).updateById(versionCaptor.capture());
        AgentVersion published = versionCaptor.getValue();
        assertThat(published.getStatus()).isEqualTo(AgentConstant.AGENT_VERSION_STATUS_PUBLISHED);
        assertThat(published.getPublishedUid()).isEqualTo(9L);
        assertThat(published.getConfigHash()).hasSize(64);

        ArgumentCaptor<AgentDefinition> definitionCaptor =
                ArgumentCaptor.forClass(AgentDefinition.class);
        verify(definitionMapper).updateById(definitionCaptor.capture());
        assertThat(definitionCaptor.getValue().getStatus())
                .isEqualTo(AgentConstant.AGENT_STATUS_PUBLISHED);
        verify(versionMapper).update(isNull(), any(LambdaUpdateWrapper.class));
    }

    private AgentDefinition definition(Integer status) {
        AgentDefinition definition = new AgentDefinition();
        definition.setId(AGENT_ID);
        definition.setTenantId(TENANT_ID);
        definition.setAgentCode("sales-assistant");
        definition.setAgentName("销售助手");
        definition.setAccessMode(AgentConstant.AGENT_ACCESS_MODE_GRANTED);
        definition.setStatus(status);
        return definition;
    }

    private AgentModelConfig publishedModelConfig() {
        AgentModelConfig config = new AgentModelConfig();
        config.setId(MODEL_CONFIG_ID);
        config.setStatus(AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED);
        config.setCredentialExpiresAt(LocalDateTime.now().plusDays(1));
        config.setAllowedModels(List.of("deepseek-chat", "deepseek-reasoner"));
        return config;
    }

    private AgentVersion draftVersion() {
        AgentVersion version = new AgentVersion();
        version.setId(VERSION_ID);
        version.setAgentId(AGENT_ID);
        version.setTenantId(TENANT_ID);
        version.setVersionNo(3);
        version.setStatus(AgentConstant.AGENT_VERSION_STATUS_DRAFT);
        version.setAgentNameSnapshot("销售助手");
        version.setModelConfigId(MODEL_CONFIG_ID);
        version.setModelName("deepseek-chat");
        version.setModelParams(modelParams());
        version.setSystemPrompt("你是销售助手");
        version.setRuntimeConfig(runtimeConfig());
        return version;
    }

    private AgentVersionSaveDTO saveDTO() {
        AgentVersionSaveDTO dto = new AgentVersionSaveDTO();
        dto.setAgentId(AGENT_ID);
        dto.setAgentName("销售助手");
        dto.setModelConfigId(MODEL_CONFIG_ID);
        dto.setModelName("deepseek-chat");
        dto.setModelParams(modelParams());
        dto.setSystemPrompt("你是销售助手");
        dto.setRuntimeConfig(runtimeConfig());
        return dto;
    }

    private AgentModelParamsDTO modelParams() {
        AgentModelParamsDTO params = new AgentModelParamsDTO();
        params.setTemperature(new BigDecimal("0.7"));
        params.setMaxTokens(4096);
        params.setTopP(new BigDecimal("0.9"));
        return params;
    }

    private AgentRuntimeConfigDTO runtimeConfig() {
        AgentRuntimeConfigDTO config = new AgentRuntimeConfigDTO();
        config.setMaxIterations(10);
        config.setTimeoutSeconds(120);
        config.setMaxToolCalls(5);
        return config;
    }

}
