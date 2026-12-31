package com.jycloud.service.agent.service.impl;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.jycloud.api.agent.constant.AgentConstant;
import com.jycloud.api.agent.dto.AgentProjectFormDTO;
import com.jycloud.api.agent.entity.AgentProject;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.api.agent.vo.AgentProjectVO;
import com.jycloud.service.agent.repository.mapper.AgentProjectContextMapper;
import com.jycloud.service.agent.repository.mapper.AgentProjectMapper;
import com.jycloud.service.agent.repository.mapper.AgentSessionMapper;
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
 * 用户个人项目隔离与删除规则测试。
 */
@ExtendWith(MockitoExtension.class)
class AgentProjectServiceImplTest {

    private static final Long USER_ID = 9L;
    private static final Long PROJECT_ID = 9001L;

    @Mock
    private AgentProjectMapper projectMapper;
    @Mock
    private AgentProjectContextMapper contextMapper;
    @Mock
    private AgentSessionMapper sessionMapper;

    private AgentProjectServiceImpl service;

    @BeforeEach
    void setUp() {
        TableInfoHelper.initTableInfo(
                new MapperBuilderAssistant(new MybatisConfiguration(), ""),
                AgentProject.class);
        service = new AgentProjectServiceImpl(contextMapper, sessionMapper);
        ReflectionTestUtils.setField(service, "baseMapper", projectMapper);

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
    void shouldCreateEnabledProjectOwnedByCurrentUser() {
        when(projectMapper.insert(any(AgentProject.class))).thenAnswer(invocation -> {
            AgentProject project = invocation.getArgument(0);
            project.setId(PROJECT_ID);
            return 1;
        });
        AgentProjectFormDTO dto = new AgentProjectFormDTO();
        dto.setProjectName(" 华东销售方案 ");
        dto.setDescription(" 项目背景 ");

        Long result = service.createProject(dto);

        ArgumentCaptor<AgentProject> captor = ArgumentCaptor.forClass(AgentProject.class);
        verify(projectMapper).insert(captor.capture());
        AgentProject project = captor.getValue();
        assertThat(result).isEqualTo(PROJECT_ID);
        assertThat(project.getUserId()).isEqualTo(USER_ID);
        assertThat(project.getProjectName()).isEqualTo("华东销售方案");
        assertThat(project.getDescription()).isEqualTo("项目背景");
        assertThat(project.getStatus()).isEqualTo(AgentConstant.AGENT_PROJECT_STATUS_ENABLED);
    }

    @Test
    void shouldRejectProjectOwnedByAnotherUser() {
        AgentProject project = project();
        project.setUserId(99L);
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project);

        assertThatThrownBy(() -> service.requireOwnedProject(PROJECT_ID))
                .isInstanceOf(SysException.class)
                .hasMessage("项目不存在或无权访问");
    }

    @Test
    void shouldRejectDeletingProjectWithSessions() {
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(sessionMapper.selectCount(any())).thenReturn(1L);

        assertThatThrownBy(() -> service.deleteProject(PROJECT_ID))
                .isInstanceOf(SysException.class)
                .hasMessageContaining("项目存在会话");

        verify(contextMapper, never()).delete(any());
        verify(projectMapper, never()).deleteById(any(AgentProject.class));
    }

    @Test
    void shouldReturnProjectSessionMetrics() {
        AgentSession session = new AgentSession();
        session.setProjectId(PROJECT_ID);
        session.setUserId(USER_ID);
        session.setLastMessageAt(LocalDateTime.of(2026, 11, 18, 9, 30));
        when(projectMapper.selectById(PROJECT_ID)).thenReturn(project());
        when(contextMapper.selectCount(any())).thenReturn(3L);
        when(sessionMapper.selectCount(any())).thenReturn(4L, 2L);
        when(sessionMapper.selectPage(any(), any())).thenAnswer(invocation -> {
            Page<AgentSession> page = invocation.getArgument(0);
            page.setRecords(List.of(session));
            return page;
        });

        AgentProjectVO result = service.getOwnedProject(PROJECT_ID);

        assertThat(result.getContextCount()).isEqualTo(3L);
        assertThat(result.getSessionCount()).isEqualTo(4L);
        assertThat(result.getRunningSessionCount()).isEqualTo(2L);
        assertThat(result.getLastMessageAt()).isEqualTo(LocalDateTime.of(2026, 11, 18, 9, 30));
    }

    private AgentProject project() {
        AgentProject project = new AgentProject();
        project.setId(PROJECT_ID);
        project.setUserId(USER_ID);
        project.setProjectName("华东销售方案");
        project.setStatus(AgentConstant.AGENT_PROJECT_STATUS_ENABLED);
        return project;
    }
}
