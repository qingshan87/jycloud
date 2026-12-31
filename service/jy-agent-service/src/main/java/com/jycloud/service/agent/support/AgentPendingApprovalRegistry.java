package com.jycloud.service.agent.support;

import com.jycloud.api.agent.entity.AgentRun;
import com.jycloud.api.agent.entity.AgentSession;
import com.jycloud.tool.common.context.LoginVal;
import io.agentscope.core.ReActAgent;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.message.ToolUseBlock;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 进程内待人工确认运行注册表。
 *
 * <p>调用链：AgentChatRuntimeService 暂停/恢复工具时使用。内存保存活跃暂停现场，
 * 数据库工具记录和 Redis AgentState 用于进程重启后的恢复；确认键按
 * tenantId + userId + sessionId 隔离。</p>
 */
@Slf4j
@Component
public class AgentPendingApprovalRegistry {

    private final Map<String, PendingApprovalHolder> approvals = new ConcurrentHashMap<>();
    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(
            runnable -> {
                Thread thread = new Thread(runnable, "agent-approval-expiry");
                thread.setDaemon(true);
                return thread;
            });

    /**
     * 注册待确认运行。
     *
     * @param approval 待确认运行
     * @param timeout 确认有效期
     * @param onExpired 超时回调
     */
    public void register(
            PendingApproval approval, Duration timeout, Runnable onExpired) {
        String key = key(
                approval.tenantId(), approval.userId(), approval.sessionId());
        PendingApprovalHolder holder = new PendingApprovalHolder(approval);
        PendingApprovalHolder existing = approvals.putIfAbsent(key, holder);
        if (existing != null) {
            throw new IllegalStateException("当前会话已有待确认工具调用");
        }
        ScheduledFuture<?> future = scheduler.schedule(() -> {
            if (approvals.remove(key, holder)) {
                try {
                    onExpired.run();
                } catch (RuntimeException e) {
                    log.error("处理工具确认超时失败, runId={}, errorType={}",
                            approval.run().getId(), e.getClass().getSimpleName());
                }
            }
        }, Math.max(timeout.toMillis(), 1), TimeUnit.MILLISECONDS);
        holder.setFuture(future);
    }

    /**
     * 取出并移除待确认运行。
     *
     * @param tenantId 租户ID
     * @param userId 用户ID
     * @param sessionId 会话ID
     * @return 待确认运行；不存在时返回 null
     */
    public PendingApproval take(String tenantId, Long userId, Long sessionId) {
        PendingApprovalHolder holder = removeHolder(tenantId, userId, sessionId);
        if (holder == null) {
            return null;
        }
        return holder.getApproval();
    }

    /**
     * 移除待确认运行，不返回给调用方。
     *
     * @param tenantId 租户ID
     * @param userId 用户ID
     * @param sessionId 会话ID
     * @return 被移除的待确认运行
     */
    public PendingApproval remove(String tenantId, Long userId, Long sessionId) {
        PendingApprovalHolder holder = removeHolder(tenantId, userId, sessionId);
        return holder == null ? null : holder.getApproval();
    }

    /**
     * 判断会话是否存在待确认运行。
     *
     * @param tenantId 租户ID
     * @param userId 用户ID
     * @param sessionId 会话ID
     * @return 是否存在
     */
    public boolean hasPending(String tenantId, Long userId, Long sessionId) {
        return approvals.containsKey(key(tenantId, userId, sessionId));
    }

    /**
     * 待确认运行。
     *
     * @param sessionId 会话ID
     * @param userId 用户ID
     * @param tenantId 租户ID
     * @param agent 暂停中的Agent实例
     * @param runtimeContext 运行时上下文
     * @param session 会话
     * @param run 运行记录
     * @param login 登录上下文
     * @param toolCalls 等待确认的工具调用
     * @param auditRecorder 工具审计记录器
     * @param replyId 回复ID
     * @param assistantContent 已生成内容
     * @param finalized 运行终态标记
     * @param expiresAt 确认过期时间
     */
    public record PendingApproval(
            Long sessionId,
            Long userId,
            String tenantId,
            ReActAgent agent,
            RuntimeContext runtimeContext,
            AgentSession session,
            AgentRun run,
            LoginVal login,
            List<ToolUseBlock> toolCalls,
            AgentToolCallAuditRecorder auditRecorder,
            AtomicReference<String> replyId,
            StringBuilder assistantContent,
            AtomicBoolean finalized,
            LocalDateTime expiresAt) {
    }

    @PreDestroy
    public void close() {
        approvals.values().forEach(holder -> {
            ScheduledFuture<?> future = holder.getFuture();
            if (future != null) {
                future.cancel(false);
            }
            holder.getApproval().agent().close();
        });
        approvals.clear();
        scheduler.shutdownNow();
    }

    private static String key(String tenantId, Long userId, Long sessionId) {
        return tenantId + ":" + userId + ":" + sessionId;
    }

    private PendingApprovalHolder removeHolder(String tenantId, Long userId, Long sessionId) {
        PendingApprovalHolder holder = approvals.remove(key(tenantId, userId, sessionId));
        if (holder == null) {
            return null;
        }
        ScheduledFuture<?> future = holder.getFuture();
        if (future != null) {
            future.cancel(false);
        }
        return holder;
    }

    private static final class PendingApprovalHolder {

        private final PendingApproval approval;
        private ScheduledFuture<?> future;

        private PendingApprovalHolder(PendingApproval approval) {
            this.approval = approval;
        }

        private PendingApproval getApproval() {
            return approval;
        }

        private ScheduledFuture<?> getFuture() {
            return future;
        }

        private void setFuture(ScheduledFuture<?> future) {
            this.future = future;
        }
    }
}
