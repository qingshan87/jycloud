package com.jycloud.service.agent.support;

import com.jycloud.api.agent.entity.AgentRun;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.tool.common.context.LoginVal;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.RuntimeContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * 待确认运行注册表测试。
 */
class AgentPendingApprovalRegistryTest {

    private AgentPendingApprovalRegistry registry;

    @AfterEach
    void tearDown() {
        if (registry != null) {
            registry.close();
        }
    }

    @Test
    void shouldExpirePendingApproval() throws InterruptedException {
        registry = new AgentPendingApprovalRegistry();
        CountDownLatch expired = new CountDownLatch(1);
        registry.register(approval(), Duration.ofMillis(30), expired::countDown);

        assertThat(registry.hasPending("000001", 9L, 4001L)).isTrue();
        assertThat(expired.await(1, TimeUnit.SECONDS)).isTrue();
        assertThat(registry.hasPending("000001", 9L, 4001L)).isFalse();
    }

    @Test
    void shouldCancelExpiryWhenApprovalIsTaken() throws InterruptedException {
        registry = new AgentPendingApprovalRegistry();
        AtomicBoolean expired = new AtomicBoolean();
        registry.register(approval(), Duration.ofMillis(80), () -> expired.set(true));

        assertThat(registry.take("000001", 9L, 4001L)).isNotNull();
        Thread.sleep(150);
        assertThat(expired).isFalse();
    }

    private AgentPendingApprovalRegistry.PendingApproval approval() {
        AgentSession session = new AgentSession();
        session.setId(4001L);
        session.setUserId(9L);
        session.setTenantId("000001");
        AgentRun run = new AgentRun();
        run.setId(5001L);
        LoginVal login = new LoginVal();
        login.setUserId("9");
        login.setTenantId("000001");
        return new AgentPendingApprovalRegistry.PendingApproval(
                4001L,
                9L,
                "000001",
                mock(ReActAgent.class),
                RuntimeContext.builder().userId("000001:9").sessionId("4001").build(),
                session,
                run,
                login,
                List.of(),
                mock(AgentToolCallAuditRecorder.class),
                new java.util.concurrent.atomic.AtomicReference<>(),
                new StringBuilder(),
                new AtomicBoolean(),
                LocalDateTime.now().plusMinutes(2));
    }
}
