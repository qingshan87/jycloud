-- =============================================================================
-- MCP 审计返回摘要字段增量升级
-- -----------------------------------------------------------------------------
-- 适用于已经执行过早期 mcp.sql 的环境。新环境直接执行最新 mcp.sql 即可，无需本脚本。
-- 本脚本不保存完整响应正文，只保存脱敏摘要、大小和 SHA-256 摘要。
-- =============================================================================

ALTER TABLE t_mcp_call_log
    ADD COLUMN error_code VARCHAR(64) NULL COMMENT '执行失败错误码' AFTER http_status,
    ADD COLUMN error_message VARCHAR(512) NULL COMMENT '脱敏后的失败信息' AFTER error_code,
    ADD COLUMN response_summary VARCHAR(1024) NULL COMMENT '脱敏、截断后的返回摘要，不保存完整响应'
        AFTER error_message,
    ADD COLUMN response_size_bytes BIGINT NULL COMMENT '返回内容字节数' AFTER response_summary,
    ADD COLUMN response_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL
        COMMENT '返回内容SHA-256摘要' AFTER response_size_bytes;
