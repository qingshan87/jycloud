package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentProjectContextFormDTO;
import com.jycloud.api.agent.entity.AgentProject;
import com.jycloud.api.agent.entity.AgentProjectContext;
import com.jycloud.service.agent.repository.mapper.AgentProjectContextMapper;
import com.jycloud.service.agent.service.AgentProjectContextService.ProjectContextSnapshot;
import com.jycloud.service.agent.service.AgentProjectService;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 项目上下文状态、提议和运行时快照测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentProjectContextServiceImplTest {

    private static final Long USER_ID = 9L;
    private static final Long PROJECT_ID = 9001L;
    private static final Long CONTEXT_ID = 9101L;
    private static final Long AGENT_ID = 2001L;
    private static final Long SESSION_ID = 4001L;
    private static final Long MESSAGE_ID = 5001L;

    @Mock
    private AgentProjectContextMapper contextMapper;
    @Mock
    private AgentProjectService projectService;

    private AgentProjectContextServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentProjectContext.class);
        service = new AgentProjectContextServiceImpl(projectService);
        ReflectionTestUtils.setField(service, "baseMapper", contextMapper);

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
    void shouldCreateEnabledContextForOwnedProject() {
        when(projectService.requireOwnedProject(PROJECT_ID)).thenReturn(project(1));
        when(contextMapper.insert(any(AgentProjectContext.class))).thenAnswer(invocation -> {
            AgentProjectContext context = invocation.getArgument(0);
            context.setId(CONTEXT_ID);
            return 1;
        });

        Long result = service.createContext(PROJECT_ID, contextForm("客户偏好简洁方案"));

        ArgumentCaptor<AgentProjectContext> captor =
                ArgumentCaptor.forClass(AgentProjectContext.class);
        verify(contextMapper).insert(captor.capture());
        AgentProjectContext context = captor.getValue();
        assertThat(result).isEqualTo(CONTEXT_ID);
        assertThat(context.getProjectId()).isEqualTo(PROJECT_ID);
        assertThat(context.getUserId()).isEqualTo(USER_ID);
        assertThat(context.getStatus())
                .isEqualTo(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_ENABLED);
        assertThat(context.getContentHash()).hasSize(64);
    }

    @Test
    void shouldRejectEditingPendingProposal() {
        AgentProjectContext pending = context(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_PENDING);
        when(projectService.requireOwnedProject(PROJECT_ID)).thenReturn(project(1));
        when(contextMapper.selectById(CONTEXT_ID)).thenReturn(pending);

        assertThatThrownBy(() -> service.updateContext(
                PROJECT_ID, CONTEXT_ID, contextForm("修改内容")))
                .isInstanceOf(SysException.class)
                .hasMessage("待确认上下文不能直接编辑");
        verify(contextMapper, never()).updateById(any(AgentProjectContext.class));
    }

    @Test
    void shouldRejectContextOwnedByAnotherUser() {
        AgentProjectContext otherUserContext =
                context(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_ENABLED);
        otherUserContext.setUserId(99L);
        when(projectService.requireOwnedProject(PROJECT_ID)).thenReturn(project(1));
        when(contextMapper.selectById(CONTEXT_ID)).thenReturn(otherUserContext);

        assertThatThrownBy(() -> service.updateContext(
                PROJECT_ID, CONTEXT_ID, contextForm("修改内容")))
                .isInstanceOf(SysException.class)
                .hasMessage("项目上下文不存在或无权访问");
    }

    @Test
    void shouldApprovePendingProposal() {
        AgentProjectContext pending = context(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_PENDING);
        when(projectService.requireOwnedProject(PROJECT_ID)).thenReturn(project(1));
        when(contextMapper.selectById(CONTEXT_ID)).thenReturn(pending);
        when(contextMapper.updateById(any(AgentProjectContext.class))).thenReturn(1);

        service.confirmProposal(PROJECT_ID, CONTEXT_ID, true);

        ArgumentCaptor<AgentProjectContext> captor =
                ArgumentCaptor.forClass(AgentProjectContext.class);
        verify(contextMapper).updateById(captor.capture());
        assertThat(captor.getValue().getStatus())
                .isEqualTo(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_ENABLED);
    }

    @Test
    void shouldRejectPendingProposalAsDisabled() {
        AgentProjectContext pending = context(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_PENDING);
        when(projectService.requireOwnedProject(PROJECT_ID)).thenReturn(project(1));
        when(contextMapper.selectById(CONTEXT_ID)).thenReturn(pending);
        when(contextMapper.updateById(any(AgentProjectContext.class))).thenReturn(1);

        service.confirmProposal(PROJECT_ID, CONTEXT_ID, false);

        ArgumentCaptor<AgentProjectContext> captor =
                ArgumentCaptor.forClass(AgentProjectContext.class);
        verify(contextMapper).updateById(captor.capture());
        assertThat(captor.getValue().getStatus())
                .isEqualTo(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_DISABLED);
    }

    @Test
    void shouldCreatePendingProposalWithTrustedSourceFields() {
        when(projectService.requireOwnedProject(PROJECT_ID, USER_ID)).thenReturn(project(1));
        when(contextMapper.insert(any(AgentProjectContext.class))).thenAnswer(invocation -> {
            AgentProjectContext context = invocation.getArgument(0);
            context.setId(CONTEXT_ID);
            return 1;
        });

        Long result = service.createProposal(
                PROJECT_ID,
                USER_ID,
                AGENT_ID,
                SESSION_ID,
                MESSAGE_ID,
                contextForm("项目约定使用中文输出"));

        ArgumentCaptor<AgentProjectContext> captor =
                ArgumentCaptor.forClass(AgentProjectContext.class);
        verify(contextMapper).insert(captor.capture());
        AgentProjectContext context = captor.getValue();
        assertThat(result).isEqualTo(CONTEXT_ID);
        assertThat(context.getStatus())
                .isEqualTo(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_PENDING);
        assertThat(context.getSourceAgentId()).isEqualTo(AGENT_ID);
        assertThat(context.getSourceSessionId()).isEqualTo(SESSION_ID);
        assertThat(context.getSourceMessageId()).isEqualTo(MESSAGE_ID);
    }

    @Test
    void shouldBuildSnapshotFromEnabledProjectContextOnly() {
        when(projectService.requireOwnedProject(PROJECT_ID, USER_ID)).thenReturn(project(1));
        AgentProjectContext context = context(AgentConstant.AGENT_PROJECT_CONTEXT_STATUS_ENABLED);
        context.setTitle("客户偏好");
        context.setContent("客户偏好简洁方案");
        context.setUpdateTime(LocalDateTime.now());
        when(contextMapper.selectList(any())).thenReturn(List.of(context));

        ProjectContextSnapshot result =
                service.buildSnapshot(PROJECT_ID, USER_ID, "整理客户方案");

        assertThat(result.isEmpty()).isFalse();
        assertThat(result.contextIds()).containsExactly(CONTEXT_ID);
        assertThat(result.prompt()).contains("客户偏好简洁方案");
        @SuppressWarnings("rawtypes")
        ArgumentCaptor<Wrapper> wrapperCaptor = ArgumentCaptor.forClass(Wrapper.class);
        verify(contextMapper).selectList(wrapperCaptor.capture());
        assertThat(wrapperCaptor.getValue().getSqlSegment())
                .contains("status", "expires_at", "user_id", "project_id");
    }

    @Test
    void shouldRejectSnapshotForDisabledProject() {
        when(projectService.requireOwnedProject(PROJECT_ID, USER_ID)).thenReturn(project(0));

        assertThatThrownBy(() -> service.buildSnapshot(PROJECT_ID, USER_ID, "查询项目信息"))
                .isInstanceOf(SysException.class)
                .hasMessage("项目已停用，不能加载项目上下文");
        verify(contextMapper, never()).selectList(any());
    }

    private AgentProjectContextFormDTO contextForm(String content) {
        AgentProjectContextFormDTO dto = new AgentProjectContextFormDTO();
        dto.setContextType(AgentConstant.AGENT_PROJECT_CONTEXT_PREFERENCE);
        dto.setTitle("客户偏好");
        dto.setContent(content);
        return dto;
    }

    private AgentProjectContext context(Integer status) {
        AgentProjectContext context = new AgentProjectContext();
        context.setId(CONTEXT_ID);
        context.setUserId(USER_ID);
        context.setProjectId(PROJECT_ID);
        context.setContextType(AgentConstant.AGENT_PROJECT_CONTEXT_PREFERENCE);
        context.setTitle("客户偏好");
        context.setContent("客户偏好简洁方案");
        context.setStatus(status);
        return context;
    }

    private AgentProject project(Integer status) {
        AgentProject project = new AgentProject();
        project.setId(PROJECT_ID);
        project.setUserId(USER_ID);
        project.setStatus(status);
        return project;
    }
}
