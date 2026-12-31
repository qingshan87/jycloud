package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentSessionCreateDTO;
import com.jycloud.api.agent.dto.AgentSessionQueryDTO;
import com.jycloud.api.agent.entity.AgentDefinition;
import com.jycloud.api.agent.entity.AgentProject;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.entity.AgentVersion;
import com.jycloud.api.agent.vo.AgentAvailableVO;
import com.jycloud.api.agent.vo.AgentSessionPageVO;
import com.jycloud.api.agent.vo.AgentSessionVO;
import com.jycloud.api.agent.vo.AgentVersionToolVO;
import com.jycloud.service.agent.repository.mapper.AgentDefinitionMapper;
import com.jycloud.service.agent.repository.mapper.AgentSessionMapper;
import com.jycloud.service.agent.repository.mapper.AgentVersionMapper;
import com.jycloud.service.agent.service.AgentAccessGrantService;
import com.jycloud.service.agent.service.AgentProjectService;
import com.jycloud.service.agent.service.AgentVersionToolService;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import io.agentscope.core.state.AgentStateStore;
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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 普通会话创建与本人访问控制测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentSessionServiceImplTest {

    private static final Long AGENT_ID = 2001L;
    private static final Long VERSION_ID = 3001L;
    private static final Long USER_ID = 9L;
    private static final Long SESSION_ID = 4001L;
    private static final Long PROJECT_ID = 9001L;

    @Mock
    private AgentSessionMapper sessionMapper;
    @Mock
    private AgentAccessGrantService accessGrantService;
    @Mock
    private AgentDefinitionMapper definitionMapper;
    @Mock
    private AgentVersionMapper versionMapper;
    @Mock
    private AgentVersionToolService versionToolService;
    @Mock
    private AgentStateStore agentStateStore;
    @Mock
    private AgentProjectService projectService;

    private AgentSessionServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentSession.class);
        service = new AgentSessionServiceImpl(
                accessGrantService,
                definitionMapper,
                versionMapper,
                versionToolService,
                agentStateStore,
                projectService);
        ReflectionTestUtils.setField(service, "baseMapper", sessionMapper);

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
    void shouldCreateOrdinarySessionWithCurrentPublishedVersion() {
        when(accessGrantService.getAvailableDetail(AGENT_ID)).thenReturn(availableAgent());
        when(definitionMapper.selectById(AGENT_ID)).thenReturn(agent());
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(sessionMapper.insert(any(AgentSession.class))).thenReturn(1);
        when(versionToolService.listByVersionId(VERSION_ID)).thenReturn(List.of(tool()));

        AgentSessionVO result = service.createOrdinarySession(createDTO());

        ArgumentCaptor<AgentSession> captor = ArgumentCaptor.forClass(AgentSession.class);
        verify(sessionMapper).insert(captor.capture());
        AgentSession session = captor.getValue();
        assertThat(session.getUserId()).isEqualTo(USER_ID);
        assertThat(session.getAgentId()).isEqualTo(AGENT_ID);
        assertThat(session.getAgentVersionId()).isEqualTo(VERSION_ID);
        assertThat(session.getProjectId()).isNull();
        assertThat(session.getStatus()).isEqualTo(AgentConstant.AGENT_SESSION_STATUS_RUNNING);
        assertThat(session.getTitle()).isEqualTo("新会话");
        assertThat(result.getAgentVersionId()).isEqualTo(VERSION_ID);
        assertThat(result.getVersionNo()).isEqualTo(3);
        assertThat(result.getTools()).extracting(AgentVersionToolVO::getToolCode)
                .containsExactly("jy_user_get_by_id");
    }

    @Test
    void shouldRejectSessionWhenAgentUnavailable() {
        AgentAvailableVO unavailable = availableAgent();
        unavailable.setAvailable(false);
        unavailable.setUnavailableReason("模型接入配置已停用");
        when(accessGrantService.getAvailableDetail(AGENT_ID)).thenReturn(unavailable);

        assertThatThrownBy(() -> service.createOrdinarySession(createDTO()))
                .isInstanceOf(SysException.class)
                .hasMessage("模型接入配置已停用");
        verify(sessionMapper, never()).insert(any(AgentSession.class));
    }

    @Test
    void shouldCreateProjectSessionWithFixedProjectId() {
        when(accessGrantService.getAvailableDetail(AGENT_ID)).thenReturn(availableAgent());
        when(definitionMapper.selectById(AGENT_ID)).thenReturn(agent());
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(projectService.requireOwnedProject(PROJECT_ID)).thenReturn(project(1));
        when(sessionMapper.insert(any(AgentSession.class))).thenReturn(1);
        when(versionToolService.listByVersionId(VERSION_ID)).thenReturn(List.of());
        AgentSessionCreateDTO dto = createDTO();
        dto.setProjectId(PROJECT_ID);

        AgentSessionVO result = service.createOrdinarySession(dto);

        ArgumentCaptor<AgentSession> captor = ArgumentCaptor.forClass(AgentSession.class);
        verify(sessionMapper).insert(captor.capture());
        assertThat(captor.getValue().getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(result.getProjectId()).isEqualTo(PROJECT_ID);
    }

    @Test
    void shouldRejectSessionForDisabledProject() {
        when(accessGrantService.getAvailableDetail(AGENT_ID)).thenReturn(availableAgent());
        when(definitionMapper.selectById(AGENT_ID)).thenReturn(agent());
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(projectService.requireOwnedProject(PROJECT_ID)).thenReturn(project(0));
        AgentSessionCreateDTO dto = createDTO();
        dto.setProjectId(PROJECT_ID);

        assertThatThrownBy(() -> service.createOrdinarySession(dto))
                .isInstanceOf(SysException.class)
                .hasMessage("项目已停用，不能创建会话");
        verify(sessionMapper, never()).insert(any(AgentSession.class));
    }

    @Test
    void shouldRejectSessionOwnedByAnotherUser() {
        AgentSession session = new AgentSession();
        session.setId(SESSION_ID);
        session.setUserId(99L);
        session.setAgentId(AGENT_ID);
        session.setAgentVersionId(VERSION_ID);
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(session);

        assertThatThrownBy(() -> service.getOwnedSession(SESSION_ID))
                .isInstanceOf(SysException.class)
                .hasMessage("会话不存在或无权访问");
    }

    @Test
    void shouldRenameOwnedSession() {
        AgentSession session = ownedSession();
        session.setTitle("新会话");
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(session);
        when(sessionMapper.updateById(any(AgentSession.class))).thenReturn(1);

        service.renameOwnedSession(SESSION_ID, "  华东销售分析  ");

        ArgumentCaptor<AgentSession> captor = ArgumentCaptor.forClass(AgentSession.class);
        verify(sessionMapper).updateById(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("华东销售分析");
    }

    @Test
    void shouldReturnOwnedSessionWithFixedVersion() {
        AgentSession session = new AgentSession();
        session.setId(SESSION_ID);
        session.setUserId(USER_ID);
        session.setAgentId(AGENT_ID);
        session.setAgentVersionId(VERSION_ID);
        session.setTitle("销售助手");
        session.setStatus(AgentConstant.AGENT_SESSION_STATUS_RUNNING);
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(session);
        when(versionMapper.selectById(VERSION_ID)).thenReturn(version());
        when(versionToolService.listByVersionId(VERSION_ID)).thenReturn(List.of(tool()));

        AgentSessionVO result = service.getOwnedSession(SESSION_ID);

        assertThat(result.getId()).isEqualTo(SESSION_ID);
        assertThat(result.getAgentVersionId()).isEqualTo(VERSION_ID);
        assertThat(result.getVersionNo()).isEqualTo(3);
        assertThat(result.getModelName()).isEqualTo("deepseek-chat");
        assertThat(result.getWelcomeMessage()).isEqualTo("你好，我可以帮你分析销售数据。");
        assertThat(result.getTools()).extracting(AgentVersionToolVO::getToolName)
                .containsExactly("根据用户ID查询用户");
    }

    @Test
    void shouldPageOnlyCurrentUsersSessions() {
        AgentSession session = ownedSession();
        session.setProjectId(PROJECT_ID);
        when(sessionMapper.selectPage(any(), any())).thenAnswer(invocation -> {
            Page<AgentSession> page = invocation.getArgument(0);
            page.setRecords(List.of(session));
            page.setTotal(1);
            return page;
        });
        when(versionMapper.selectBatchIds(any())).thenReturn(List.of(version()));
        when(projectService.requireOwnedProject(PROJECT_ID)).thenReturn(project(1));

        AgentSessionQueryDTO query = new AgentSessionQueryDTO();
        query.setPageNum(1);
        query.setPageSize(10);

        IPage<AgentSessionPageVO> result = service.pageOwnedSessions(query);

        assertThat(result.getTotal()).isEqualTo(1);
        assertThat(result.getRecords()).hasSize(1);
        assertThat(result.getRecords().get(0).getAgentName()).isEqualTo("销售助手");
        assertThat(result.getRecords().get(0).getVersionNo()).isEqualTo(3);
        assertThat(result.getRecords().get(0).getProjectName()).isEqualTo("华东销售项目");
    }

    @Test
    void shouldRejectUnsupportedSessionScope() {
        AgentSessionQueryDTO query = new AgentSessionQueryDTO();
        query.setPageNum(1);
        query.setPageSize(10);
        query.setSessionScope(9);

        assertThatThrownBy(() -> service.pageOwnedSessions(query))
                .isInstanceOf(SysException.class)
                .hasMessage("会话范围不正确");
    }

    @Test
    void shouldCloseAndArchiveOwnedSession() {
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(ownedSession(), ownedSession());
        when(sessionMapper.updateById(any(AgentSession.class))).thenReturn(1);

        service.closeOwnedSession(SESSION_ID);
        service.archiveOwnedSession(SESSION_ID);

        ArgumentCaptor<AgentSession> captor = ArgumentCaptor.forClass(AgentSession.class);
        verify(sessionMapper, org.mockito.Mockito.times(2)).updateById(captor.capture());
        assertThat(captor.getAllValues().get(0).getStatus())
                .isEqualTo(AgentConstant.AGENT_SESSION_STATUS_CLOSED);
        assertThat(captor.getAllValues().get(0).getClosedAt()).isNotNull();
        assertThat(captor.getAllValues().get(1).getStatus())
                .isEqualTo(AgentConstant.AGENT_SESSION_STATUS_ARCHIVED);
    }

    @Test
    void shouldDeleteOnlyOwnedSession() {
        when(sessionMapper.selectById(SESSION_ID)).thenReturn(ownedSession());
        when(sessionMapper.deleteById(anyLong())).thenReturn(1);

        service.deleteOwnedSession(SESSION_ID);

        verify(sessionMapper).deleteById(SESSION_ID);
    }

    private AgentSessionCreateDTO createDTO() {
        AgentSessionCreateDTO dto = new AgentSessionCreateDTO();
        dto.setAgentId(AGENT_ID);
        return dto;
    }

    private AgentAvailableVO availableAgent() {
        AgentAvailableVO vo = new AgentAvailableVO();
        vo.setId(AGENT_ID);
        vo.setAgentVersionId(VERSION_ID);
        vo.setVersionNo(3);
        vo.setModelName("deepseek-chat");
        vo.setAvailable(true);
        return vo;
    }

    private AgentDefinition agent() {
        AgentDefinition agent = new AgentDefinition();
        agent.setId(AGENT_ID);
        agent.setAgentName("销售助手");
        return agent;
    }

    private AgentVersion version() {
        AgentVersion version = new AgentVersion();
        version.setId(VERSION_ID);
        version.setAgentId(AGENT_ID);
        version.setVersionNo(3);
        version.setModelName("deepseek-chat");
        version.setAgentNameSnapshot("销售助手");
        version.setWelcomeMessage("你好，我可以帮你分析销售数据。");
        version.setSuggestedPrompts(List.of("查询本月销售额"));
        return version;
    }

    private AgentProject project(Integer status) {
        AgentProject project = new AgentProject();
        project.setId(PROJECT_ID);
        project.setUserId(USER_ID);
        project.setProjectName("华东销售项目");
        project.setStatus(status);
        return project;
    }

    private AgentSession ownedSession() {
        AgentSession session = new AgentSession();
        session.setId(SESSION_ID);
        session.setUserId(USER_ID);
        session.setAgentId(AGENT_ID);
        session.setAgentVersionId(VERSION_ID);
        session.setTitle("销售助手");
        session.setStatus(AgentConstant.AGENT_SESSION_STATUS_RUNNING);
        return session;
    }

    private AgentVersionToolVO tool() {
        AgentVersionToolVO tool = new AgentVersionToolVO();
        tool.setToolCode("jy_user_get_by_id");
        tool.setToolName("根据用户ID查询用户");
        tool.setExecutionMode(1);
        return tool;
    }
}
