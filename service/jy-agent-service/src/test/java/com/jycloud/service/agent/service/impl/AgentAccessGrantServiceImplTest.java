package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentAccessGrantSaveDTO;
import com.jycloud.api.agent.dto.AgentAvailableQueryDTO;
import com.jycloud.api.agent.entity.AgentAccessGrant;
import com.jycloud.api.agent.entity.AgentDefinition;
import com.jycloud.api.agent.entity.AgentModelConfig;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.vo.AgentAvailableVO;
import com.jycloud.api.user.client.IUserClient;
import com.jycloud.api.user.client.IUserShiroClient;
import com.jycloud.api.user.entity.UserDept;
import com.jycloud.api.user.vo.UserVO;
import com.jycloud.service.agent.repository.mapper.AgentAccessGrantMapper;
import com.jycloud.service.agent.repository.mapper.AgentDefinitionMapper;
import com.jycloud.service.agent.repository.mapper.AgentModelConfigMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.tool.common.api.ServerResponse;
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

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Agent 指定授权与用户可用范围测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentAccessGrantServiceImplTest {

    private static final Long AGENT_ID = 2001L;
    private static final Long VERSION_ID = 3001L;
    private static final Long MODEL_CONFIG_ID = 1001L;
    private static final Long USER_ID = 9L;
    private static final Long ROLE_ID = 88L;

    @Mock
    private AgentAccessGrantMapper grantMapper;
    @Mock
    private AgentDefinitionMapper definitionMapper;
    @Mock
    private AgentVersionMapper versionMapper;
    @Mock
    private AgentModelConfigMapper modelConfigMapper;
    @Mock
    private IUserClient userClient;
    @Mock
    private IUserShiroClient userShiroClient;

    private AgentAccessGrantServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentAccessGrant.class);
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentDefinition.class);
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentVersion.class);
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentModelConfig.class);
        service = new AgentAccessGrantServiceImpl(
                definitionMapper,
                versionMapper,
                modelConfigMapper,
                userClient,
                userShiroClient);
        ReflectionTestUtils.setField(service, "baseMapper", grantMapper);

        LoginVal login = new LoginVal();
        login.setUserId(String.valueOf(USER_ID));
        login.setTenantId("000001");
        UserContext.set(login);
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    void shouldAddUserGrantAfterTenantValidation() {
        when(definitionMapper.selectById(AGENT_ID)).thenReturn(publishedAgent(1));
        when(userClient.getUsersByTenantAndIds("000001", List.of(String.valueOf(USER_ID))))
                .thenReturn(ServerResponse.successData(List.of(user())));
        when(grantMapper.selectList(any())).thenReturn(List.of());
        when(grantMapper.insert(any(AgentAccessGrant.class))).thenReturn(1);

        service.addGrants(saveDTO());

        ArgumentCaptor<AgentAccessGrant> captor =
                ArgumentCaptor.forClass(AgentAccessGrant.class);
        verify(grantMapper).insert(captor.capture());
        assertThat(captor.getValue().getAgentId()).isEqualTo(AGENT_ID);
        assertThat(captor.getValue().getSubjectType())
                .isEqualTo(AgentConstant.AGENT_GRANT_SUBJECT_USER);
        assertThat(captor.getValue().getSubjectId()).isEqualTo(USER_ID);
    }

    @Test
    void shouldIncludeRoleGrantedAgentForCurrentUser() {
        AgentAccessGrant grant = new AgentAccessGrant();
        grant.setAgentId(AGENT_ID);
        grant.setSubjectType(AgentConstant.AGENT_GRANT_SUBJECT_ROLE);
        grant.setSubjectId(ROLE_ID);
        when(definitionMapper.selectList(any())).thenReturn(List.of(publishedAgent(1)));
        when(grantMapper.selectList(any())).thenReturn(List.of(grant));
        when(versionMapper.selectList(any())).thenReturn(List.of(publishedVersion()));
        when(modelConfigMapper.selectBatchIds(any())).thenReturn(List.of(publishedModelConfig()));
        when(userShiroClient.getRoleIds(String.valueOf(USER_ID), "000001"))
                .thenReturn(ServerResponse.successData(Set.of(ROLE_ID)));
        when(userClient.getUserDept("000001", String.valueOf(USER_ID)))
                .thenReturn(ServerResponse.successData(userDept()));

        AgentAvailableVO available = service.pageAvailable(new AgentAvailableQueryDTO())
                .getRecords().getFirst();

        assertThat(available.getId()).isEqualTo(AGENT_ID);
        assertThat(available.getAgentVersionId()).isEqualTo(VERSION_ID);
        assertThat(available.getAvailable()).isTrue();
    }

    @Test
    void shouldIncludeDeptGrantedAgentForCurrentUser() {
        AgentAccessGrant grant = new AgentAccessGrant();
        grant.setAgentId(AGENT_ID);
        grant.setSubjectType(AgentConstant.AGENT_GRANT_SUBJECT_DEPT);
        grant.setSubjectId(10L);
        when(definitionMapper.selectList(any())).thenReturn(List.of(publishedAgent(1)));
        when(grantMapper.selectList(any())).thenReturn(List.of(grant));
        when(versionMapper.selectList(any())).thenReturn(List.of(publishedVersion()));
        when(modelConfigMapper.selectBatchIds(any())).thenReturn(List.of(publishedModelConfig()));
        when(userShiroClient.getRoleIds(String.valueOf(USER_ID), "000001"))
                .thenReturn(ServerResponse.successData(Set.of()));
        when(userClient.getUserDept("000001", String.valueOf(USER_ID)))
                .thenReturn(ServerResponse.successData(userDept()));

        AgentAvailableVO available = service.pageAvailable(new AgentAvailableQueryDTO())
                .getRecords().getFirst();

        assertThat(available.getId()).isEqualTo(AGENT_ID);
        assertThat(available.getAvailable()).isTrue();
    }

    @Test
    void shouldExposePublicAgentWithoutExplicitGrant() {
        when(definitionMapper.selectList(any()))
                .thenReturn(List.of(publishedAgent(AgentConstant.AGENT_ACCESS_MODE_PUBLIC)));
        when(grantMapper.selectList(any())).thenReturn(List.of());
        when(versionMapper.selectList(any())).thenReturn(List.of(publishedVersion()));
        when(modelConfigMapper.selectBatchIds(any())).thenReturn(List.of(publishedModelConfig()));
        when(userShiroClient.getRoleIds(String.valueOf(USER_ID), "000001"))
                .thenReturn(ServerResponse.successData(Set.of()));
        when(userClient.getUserDept("000001", String.valueOf(USER_ID)))
                .thenReturn(ServerResponse.successData(userDept()));

        AgentAvailableVO available = service.pageAvailable(new AgentAvailableQueryDTO())
                .getRecords().getFirst();

        assertThat(available.getId()).isEqualTo(AGENT_ID);
        assertThat(available.getAvailable()).isTrue();
    }

    @Test
    void shouldExcludeGrantedAgentWhenCurrentUserDoesNotMatch() {
        AgentAccessGrant grant = new AgentAccessGrant();
        grant.setAgentId(AGENT_ID);
        grant.setSubjectType(AgentConstant.AGENT_GRANT_SUBJECT_ROLE);
        grant.setSubjectId(ROLE_ID);
        when(definitionMapper.selectList(any())).thenReturn(List.of(publishedAgent(1)));
        when(grantMapper.selectList(any())).thenReturn(List.of(grant));
        when(versionMapper.selectList(any())).thenReturn(List.of(publishedVersion()));
        when(modelConfigMapper.selectBatchIds(any())).thenReturn(List.of(publishedModelConfig()));
        when(userShiroClient.getRoleIds(String.valueOf(USER_ID), "000001"))
                .thenReturn(ServerResponse.successData(Set.of(99L)));
        when(userClient.getUserDept("000001", String.valueOf(USER_ID)))
                .thenReturn(ServerResponse.successData(userDept()));

        assertThat(service.pageAvailable(new AgentAvailableQueryDTO()).getRecords()).isEmpty();
    }

    @Test
    void shouldKeepAgentVisibleButUnavailableWhenModelConfigDisabled() {
        AgentModelConfig modelConfig = publishedModelConfig();
        modelConfig.setStatus(AgentConstant.MODEL_CONFIG_STATUS_DISABLED);
        when(definitionMapper.selectList(any()))
                .thenReturn(List.of(publishedAgent(AgentConstant.AGENT_ACCESS_MODE_PUBLIC)));
        when(grantMapper.selectList(any())).thenReturn(List.of());
        when(versionMapper.selectList(any())).thenReturn(List.of(publishedVersion()));
        when(modelConfigMapper.selectBatchIds(any())).thenReturn(List.of(modelConfig));
        when(userShiroClient.getRoleIds(String.valueOf(USER_ID), "000001"))
                .thenReturn(ServerResponse.successData(Set.of()));
        when(userClient.getUserDept("000001", String.valueOf(USER_ID)))
                .thenReturn(ServerResponse.successData(userDept()));

        AgentAvailableVO available = service.pageAvailable(new AgentAvailableQueryDTO())
                .getRecords().getFirst();

        assertThat(available.getAvailable()).isFalse();
        assertThat(available.getUnavailableReason()).isEqualTo("模型接入配置已停用");
    }

    private AgentDefinition publishedAgent(Integer accessMode) {
        AgentDefinition agent = new AgentDefinition();
        agent.setId(AGENT_ID);
        agent.setAgentCode("sales-assistant");
        agent.setAgentName("销售助手");
        agent.setAccessMode(accessMode);
        agent.setStatus(AgentConstant.AGENT_STATUS_PUBLISHED);
        return agent;
    }

    private AgentVersion publishedVersion() {
        AgentVersion version = new AgentVersion();
        version.setId(VERSION_ID);
        version.setAgentId(AGENT_ID);
        version.setVersionNo(2);
        version.setStatus(AgentConstant.AGENT_VERSION_STATUS_PUBLISHED);
        version.setModelConfigId(MODEL_CONFIG_ID);
        version.setModelName("deepseek-chat");
        return version;
    }

    private AgentModelConfig publishedModelConfig() {
        AgentModelConfig config = new AgentModelConfig();
        config.setId(MODEL_CONFIG_ID);
        config.setStatus(AgentConstant.MODEL_CONFIG_STATUS_PUBLISHED);
        config.setCredentialExpiresAt(LocalDateTime.now().plusDays(1));
        return config;
    }

    private UserVO user() {
        UserVO user = new UserVO();
        user.setUserId(USER_ID);
        user.setRealname("张三");
        user.setDeptId(10L);
        return user;
    }

    private UserDept userDept() {
        UserDept userDept = new UserDept();
        userDept.setUserId(USER_ID);
        userDept.setDeptId(10L);
        userDept.setTenantId("000001");
        return userDept;
    }

    private AgentAccessGrantSaveDTO saveDTO() {
        AgentAccessGrantSaveDTO dto = new AgentAccessGrantSaveDTO();
        dto.setAgentId(AGENT_ID);
        dto.setSubjectType(AgentConstant.AGENT_GRANT_SUBJECT_USER);
        dto.setSubjectIds(List.of(USER_ID));
        return dto;
    }
}
