package com.jycloud.api.agent.constant;

/**
 * Agent 平台 API 常量。
 */
public interface AgentConstant {

    /**
     * OpenAI 兼容协议。
     */
    Integer MODEL_PROTOCOL_OPENAI_COMPATIBLE = 1;

    /**
     * 模型接入配置草稿。
     */
    Integer MODEL_CONFIG_STATUS_DRAFT = 0;

    /**
     * 模型接入配置已发布。
     */
    Integer MODEL_CONFIG_STATUS_PUBLISHED = 1;

    /**
     * 模型接入配置已停用。
     */
    Integer MODEL_CONFIG_STATUS_DISABLED = 2;

    /**
     * Agent 使用范围：指定授权。
     */
    Integer AGENT_ACCESS_MODE_GRANTED = 1;

    /**
     * Agent 使用范围：租户内公开。
     */
    Integer AGENT_ACCESS_MODE_PUBLIC = 2;

    /**
     * Agent 定义草稿。
     */
    Integer AGENT_STATUS_DRAFT = 0;

    /**
     * Agent 定义已发布。
     */
    Integer AGENT_STATUS_PUBLISHED = 1;

    /**
     * Agent 定义已停用。
     */
    Integer AGENT_STATUS_DISABLED = 2;

    /**
     * Agent 版本草稿。
     */
    Integer AGENT_VERSION_STATUS_DRAFT = 0;

    /**
     * Agent 版本当前发布。
     */
    Integer AGENT_VERSION_STATUS_PUBLISHED = 1;

    /**
     * Agent 版本历史发布。
     */
    Integer AGENT_VERSION_STATUS_HISTORICAL = 2;

    /**
     * Agent 工具来源：JYCloud MCP。
     */
    Integer AGENT_TOOL_SOURCE_MCP = 1;

    /**
     * Agent 工具来源：内置工具。
     */
    Integer AGENT_TOOL_SOURCE_BUILTIN = 2;

    /**
     * 工具自动执行。
     */
    Integer AGENT_TOOL_EXECUTION_AUTO = 1;

    /**
     * 工具执行前确认。
     */
    Integer AGENT_TOOL_EXECUTION_CONFIRM = 2;

    /**
     * 工具权限：允许。
     */
    Integer AGENT_TOOL_PERMISSION_ALLOW = 1;

    /**
     * 工具权限：执行前确认。
     */
    Integer AGENT_TOOL_PERMISSION_ASK = 2;

    /**
     * 工具权限：拒绝。
     */
    Integer AGENT_TOOL_PERMISSION_DENY = 3;

    /**
     * 工具调用等待执行。
     */
    Integer AGENT_TOOL_CALL_STATUS_WAITING = 0;

    /**
     * 工具调用等待确认。
     */
    Integer AGENT_TOOL_CALL_STATUS_PENDING_CONFIRM = 1;

    /**
     * 工具调用执行中。
     */
    Integer AGENT_TOOL_CALL_STATUS_EXECUTING = 2;

    /**
     * 工具调用成功。
     */
    Integer AGENT_TOOL_CALL_STATUS_SUCCESS = 3;

    /**
     * 工具调用被拒绝。
     */
    Integer AGENT_TOOL_CALL_STATUS_DENIED = 4;

    /**
     * 工具调用失败。
     */
    Integer AGENT_TOOL_CALL_STATUS_FAILED = 5;

    /**
     * 工具调用已取消。
     */
    Integer AGENT_TOOL_CALL_STATUS_CANCELLED = 6;

    /**
     * 工具确认过期。
     */
    Integer AGENT_TOOL_CALL_STATUS_EXPIRED = 7;

    /**
     * 人工确认：批准执行。
     */
    Integer AGENT_APPROVAL_DECISION_APPROVE = 1;

    /**
     * 人工确认：拒绝执行。
     */
    Integer AGENT_APPROVAL_DECISION_REJECT = 2;

    /**
     * 项目停用。
     */
    Integer AGENT_PROJECT_STATUS_DISABLED = 0;

    /**
     * 项目启用。
     */
    Integer AGENT_PROJECT_STATUS_ENABLED = 1;

    /**
     * 项目上下文：事实。
     */
    Integer AGENT_PROJECT_CONTEXT_FACT = 1;

    /**
     * 项目上下文：偏好。
     */
    Integer AGENT_PROJECT_CONTEXT_PREFERENCE = 2;

    /**
     * 项目上下文：任务摘要。
     */
    Integer AGENT_PROJECT_CONTEXT_SUMMARY = 3;

    /**
     * 项目上下文：产物。
     */
    Integer AGENT_PROJECT_CONTEXT_ARTIFACT = 4;

    /**
     * 项目上下文：引用。
     */
    Integer AGENT_PROJECT_CONTEXT_REFERENCE = 5;

    /**
     * 项目上下文停用。
     */
    Integer AGENT_PROJECT_CONTEXT_STATUS_DISABLED = 0;

    /**
     * 项目上下文有效。
     */
    Integer AGENT_PROJECT_CONTEXT_STATUS_ENABLED = 1;

    /**
     * 项目上下文等待用户确认。
     */
    Integer AGENT_PROJECT_CONTEXT_STATUS_PENDING = 2;

    /**
     * 授权对象：用户。
     */
    Integer AGENT_GRANT_SUBJECT_USER = 1;

    /**
     * 授权对象：角色。
     */
    Integer AGENT_GRANT_SUBJECT_ROLE = 2;

    /**
     * 授权对象：部门。
     */
    Integer AGENT_GRANT_SUBJECT_DEPT = 3;

    /**
     * 会话进行中。
     */
    Integer AGENT_SESSION_STATUS_RUNNING = 0;

    /**
     * 会话已结束。
     */
    Integer AGENT_SESSION_STATUS_CLOSED = 1;

    /**
     * 会话已归档。
     */
    Integer AGENT_SESSION_STATUS_ARCHIVED = 2;

    /**
     * 会话范围：项目会话。
     */
    Integer AGENT_SESSION_SCOPE_PROJECT = 1;

    /**
     * 会话范围：普通会话。
     */
    Integer AGENT_SESSION_SCOPE_ORDINARY = 2;

    /**
     * 消息角色：用户。
     */
    Integer AGENT_MESSAGE_ROLE_USER = 1;

    /**
     * 消息角色：助手。
     */
    Integer AGENT_MESSAGE_ROLE_ASSISTANT = 2;

    /**
     * 消息格式：文本。
     */
    Integer AGENT_MESSAGE_FORMAT_TEXT = 1;

    /**
     * 消息格式：Markdown。
     */
    Integer AGENT_MESSAGE_FORMAT_MARKDOWN = 2;

    /**
     * 运行中。
     */
    Integer AGENT_RUN_STATUS_RUNNING = 0;

    /**
     * 运行成功。
     */
    Integer AGENT_RUN_STATUS_SUCCESS = 1;

    /**
     * 运行失败。
     */
    Integer AGENT_RUN_STATUS_FAILED = 2;

    /**
     * 运行已取消。
     */
    Integer AGENT_RUN_STATUS_CANCELLED = 3;

    /**
     * 运行已中断。
     */
    Integer AGENT_RUN_STATUS_INTERRUPTED = 4;
}
