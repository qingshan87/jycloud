package com.jycloud.web.agent.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.jycloud.api.agent.constant.AgentPermissionConstant;
import com.jycloud.api.agent.dto.AgentApprovalDTO;
import com.jycloud.api.agent.dto.AgentChatMessageDTO;
import com.jycloud.api.agent.dto.AgentSessionCreateDTO;
import com.jycloud.api.agent.dto.AgentSessionQueryDTO;
import com.jycloud.api.agent.dto.AgentSessionRenameDTO;
import com.jycloud.api.agent.vo.AgentChatStreamEventVO;
import com.jycloud.api.agent.vo.AgentMessageVO;
import com.jycloud.api.agent.vo.AgentSessionVO;
import com.jycloud.api.agent.vo.AgentSessionPageVO;
import com.jycloud.api.agent.vo.AgentToolCallVO;
import com.jycloud.service.agent.service.AgentChatRuntimeService;
import com.jycloud.service.agent.service.AgentMessageService;
import com.jycloud.service.agent.service.AgentSessionService;
import com.jycloud.service.agent.service.AgentToolCallService;
import com.jycloud.tool.common.api.ServerResponse;
import com.jycloud.tool.common.base.QueryRequest;
import com.jycloud.tool.common.constant.ServiceConstant;
import com.jycloud.tool.permission.annotation.RequirePermission;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.Disposable;
import reactor.core.publisher.Flux;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * 当前用户的 Agent 会话接口。
 */
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping(ServiceConstant.SYSTEM_PATH_PREFIX + "/chat/session")
@Tag(name = "[用户接口]-Agent会话", description = "创建和查询当前用户的Agent会话")
public class AgentSessionController {

    private final AgentSessionService sessionService;
    private final AgentChatRuntimeService chatRuntimeService;
    private final AgentMessageService messageService;
    private final AgentToolCallService toolCallService;

    /**
     * 从 Agent 创建普通会话。
     *
     * @param dto 创建请求
     * @return 新会话信息
     */
    @Operation(summary = "创建普通Agent会话", description = AgentPermissionConstant.AGENT_USE)
    @PostMapping("/create")
    @RequirePermission(AgentPermissionConstant.AGENT_USE)
    public ServerResponse<AgentSessionVO> create(@Valid @RequestBody AgentSessionCreateDTO dto) {
        return ServerResponse.successData(sessionService.createOrdinarySession(dto));
    }

    /**
     * 分页查询当前用户本人的会话。
     *
     * @param query 查询条件
     * @return 会话分页
     */
    @Operation(summary = "分页查询本人会话", description = "仅查询当前登录用户本人会话")
    @GetMapping("/page")
    public ServerResponse<IPage<AgentSessionPageVO>> page(
            @Valid @ParameterObject AgentSessionQueryDTO query) {
        return ServerResponse.successData(sessionService.pageOwnedSessions(query));
    }

    /**
     * 查询当前用户本人的会话详情。
     *
     * @param sessionId 会话ID
     * @return 会话信息
     */
    @Operation(summary = "查询本人Agent会话", description = AgentPermissionConstant.AGENT_USE)
    @GetMapping("/detail/{sessionId}")
    @RequirePermission(AgentPermissionConstant.AGENT_USE)
    public ServerResponse<AgentSessionVO> detail(@PathVariable Long sessionId) {
        return ServerResponse.successData(sessionService.getOwnedSession(sessionId));
    }

    /**
     * 重命名当前用户本人的会话。
     *
     * @param sessionId 会话ID
     * @param dto 重命名请求
     * @return 处理结果
     */
    @Operation(summary = "重命名本人会话", description = "仅允许操作当前登录用户本人会话")
    @PostMapping("/rename/{sessionId}")
    public ServerResponse<Void> rename(
            @PathVariable Long sessionId,
            @Valid @RequestBody AgentSessionRenameDTO dto) {
        sessionService.renameOwnedSession(sessionId, dto.getTitle());
        return ServerResponse.successMsg("会话标题已更新");
    }

    /**
     * 分页查询当前用户本人的会话消息。
     *
     * @param sessionId 会话ID
     * @param query 分页参数
     * @return 消息分页
     */
    @Operation(summary = "分页查询本人会话消息", description = AgentPermissionConstant.AGENT_USE)
    @GetMapping("/messages/{sessionId}")
    @RequirePermission(AgentPermissionConstant.AGENT_USE)
    public ServerResponse<IPage<AgentMessageVO>> messages(
            @PathVariable Long sessionId,
            @ParameterObject QueryRequest query) {
        return ServerResponse.successData(
                messageService.pageOwnedSessionMessages(sessionId, query));
    }

    /**
     * 查询当前用户本人的会话工具调用轨迹。
     *
     * @param sessionId 会话ID
     * @return 工具调用轨迹
     */
    @Operation(summary = "查询本人会话工具调用轨迹", description = AgentPermissionConstant.AGENT_USE)
    @GetMapping("/tool-calls/{sessionId}")
    @RequirePermission(AgentPermissionConstant.AGENT_USE)
    public ServerResponse<List<AgentToolCallVO>> toolCalls(@PathVariable Long sessionId) {
        return ServerResponse.successData(
                toolCallService.listOwnedSessionToolCalls(sessionId));
    }

    /**
     * 结束当前用户本人的会话。
     *
     * @param sessionId 会话ID
     * @return 处理结果
     */
    @Operation(summary = "结束本人会话", description = "仅允许操作当前登录用户本人会话")
    @PostMapping("/close/{sessionId}")
    public ServerResponse<Void> close(@PathVariable Long sessionId) {
        sessionService.closeOwnedSession(sessionId);
        return ServerResponse.successMsg("会话已结束");
    }

    /**
     * 归档当前用户本人的会话。
     *
     * @param sessionId 会话ID
     * @return 处理结果
     */
    @Operation(summary = "归档本人会话", description = "仅允许操作当前登录用户本人会话")
    @PostMapping("/archive/{sessionId}")
    public ServerResponse<Void> archive(@PathVariable Long sessionId) {
        sessionService.archiveOwnedSession(sessionId);
        return ServerResponse.successMsg("会话已归档");
    }

    /**
     * 删除当前用户本人的会话。
     *
     * @param sessionId 会话ID
     * @return 处理结果
     */
    @Operation(summary = "删除本人会话", description = "仅允许操作当前登录用户本人会话")
    @PostMapping("/delete/{sessionId}")
    public ServerResponse<Void> delete(@PathVariable Long sessionId) {
        sessionService.deleteOwnedSession(sessionId);
        return ServerResponse.successMsg("会话已删除");
    }

    /**
     * 发送用户消息并通过 SSE 返回 Agent 流式回复。
     *
     * @param sessionId 会话ID
     * @param dto 消息请求
     * @return SSE事件流
     */
    @Operation(summary = "发送消息并流式返回", description = AgentPermissionConstant.AGENT_USE)
    @PostMapping(value = "/stream/{sessionId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @RequirePermission(AgentPermissionConstant.AGENT_USE)
    public SseEmitter stream(
            @PathVariable Long sessionId,
            @Valid @RequestBody AgentChatMessageDTO dto) {
        return sseEmitter(chatRuntimeService.streamMessage(sessionId, dto.getMessage()));
    }

    /**
     * 提交工具调用人工确认结果并恢复执行。
     *
     * @param sessionId 会话ID
     * @param dto 确认请求
     * @return 恢复后的SSE事件流
     */
    @Operation(summary = "确认并恢复工具调用", description = AgentPermissionConstant.AGENT_USE)
    @PostMapping(value = "/approval/{sessionId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @RequirePermission(AgentPermissionConstant.AGENT_USE)
    public SseEmitter approval(
            @PathVariable Long sessionId,
            @Valid @RequestBody AgentApprovalDTO dto) {
        return sseEmitter(chatRuntimeService.resumeApproval(sessionId, dto));
    }

    private static SseEmitter sseEmitter(Flux<AgentChatStreamEventVO> events) {
        SseEmitter emitter = new SseEmitter(Duration.ofMinutes(10).toMillis());
        AtomicReference<Disposable> subscriptionRef = new AtomicReference<>();
        Disposable subscription = events.subscribe(
                event -> sendEvent(emitter, subscriptionRef, event),
                emitter::completeWithError,
                emitter::complete);
        subscriptionRef.set(subscription);
        emitter.onCompletion(subscription::dispose);
        emitter.onTimeout(() -> {
            Disposable current = subscriptionRef.get();
            if (current != null) {
                current.dispose();
            }
            emitter.complete();
        });
        emitter.onError(_error -> {
            Disposable current = subscriptionRef.get();
            if (current != null) {
                current.dispose();
            }
        });
        return emitter;
    }

    private static void sendEvent(
            SseEmitter emitter,
            AtomicReference<Disposable> subscriptionRef,
            AgentChatStreamEventVO event) {
        try {
            emitter.send(SseEmitter.event()
                    .name(event.getType())
                    .data(event, MediaType.APPLICATION_JSON));
        } catch (Exception e) {
            Disposable current = subscriptionRef.get();
            if (current != null) {
                current.dispose();
            }
            emitter.complete();
        }
    }
}
