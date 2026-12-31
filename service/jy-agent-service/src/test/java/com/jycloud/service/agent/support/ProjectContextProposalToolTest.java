package com.jycloud.service.agent.support;

import com.jycloud.api.agent.dto.AgentProjectContextFormDTO;
import com.jycloud.service.agent.service.AgentProjectContextService;
import com.jycloud.tool.common.context.LoginVal;
import com.jycloud.tool.common.context.UserContext;
import com.jycloud.tool.common.exception.SysException;
import io.agentscope.core.agent.RuntimeContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 项目上下文提议工具的可信身份与待确认语义测试。
 */
@ExtendWith(MockitoExtension.class)
class ProjectContextProposalToolTest {

    @Mock
    private AgentProjectContextService projectContextService;

    @Test
    void shouldCreatePendingProposalWithServerSideIdentity() {
        LoginVal login = login();
        ProjectContextProposalTool tool = new ProjectContextProposalTool(
                projectContextService, 9001L, 9L, 2001L, 4001L, 5001L, login);
        when(projectContextService.createProposal(
                eq(9001L), eq(9L), eq(2001L), eq(4001L), eq(5001L), any()))
                .thenReturn(9101L);

        String result = tool.propose(
                2,
                "客户偏好",
                "客户偏好简洁方案",
                RuntimeContext.empty());

        assertThat(result).contains("待用户确认", "9101");
        ArgumentCaptor<AgentProjectContextFormDTO> captor =
                ArgumentCaptor.forClass(AgentProjectContextFormDTO.class);
        verify(projectContextService).createProposal(
                eq(9001L), eq(9L), eq(2001L), eq(4001L), eq(5001L), captor.capture());
        assertThat(captor.getValue().getContextType()).isEqualTo(2);
        assertThat(captor.getValue().getContent()).isEqualTo("客户偏好简洁方案");
        assertThat(UserContext.get()).isNull();
    }

    @Test
    void shouldRejectProposalOutsideProjectSession() {
        ProjectContextProposalTool tool = new ProjectContextProposalTool(
                projectContextService, null, 9L, 2001L, 4001L, 5001L, login());

        assertThatThrownBy(() -> tool.propose(
                1, "事实", "项目预算为一千万元", RuntimeContext.empty()))
                .isInstanceOf(SysException.class)
                .hasMessage("当前不是项目会话，不能保存项目上下文");
        verify(projectContextService, never()).createProposal(
                any(), any(), any(), any(), any(), any());
    }

    private LoginVal login() {
        LoginVal login = new LoginVal();
        login.setUserId("9");
        login.setTenantId("000001");
        return login;
    }
}
