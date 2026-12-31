-- =============================================================================
-- ERP P0 04: 通用单据、审计、通知与 ERP-WMS 集成
-- MySQL 8.0+ / utf8mb4 / InnoDB
-- =============================================================================

SET NAMES utf8mb4;

-- 1. 单据关系链
CREATE TABLE IF NOT EXISTS t_erp_document_relation (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    source_type           VARCHAR(64)   NOT NULL                 COMMENT '来源业务类型：PURCHASE_REQUISITION=采购申请，QUOTATION=销售报价，PURCHASE_ORDER=采购订单，PURCHASE_RETURN=采购退货单，SALES_ORDER=销售订单，SALES_RETURN=销售退货单，SHIPMENT=发货单，TRANSFER_ORDER=调拨单，ADJUSTMENT_ORDER=库存调整单',
    source_id             BIGINT        NOT NULL                 COMMENT '来源业务ID',
    target_type           VARCHAR(64)   NOT NULL                 COMMENT '目标业务类型：取值与source_type相同',
    target_id             BIGINT        NOT NULL                 COMMENT '目标业务ID',
    relation_type         VARCHAR(32)   NOT NULL                 COMMENT '关系类型：CONVERTED_TO=来源单据转换为目标单据，REVERSED_BY=来源单据被目标单据冲销，ADJUSTS=来源单据调整目标单据',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，关系记录禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_document_relation (
        tenant_id, source_type, source_id, target_type, target_id, relation_type
    ),
    KEY idx_erp_document_relation_source (tenant_id, source_type, source_id),
    KEY idx_erp_document_relation_target (tenant_id, target_type, target_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP业务单据关系链';

-- 2. 附件元数据
CREATE TABLE IF NOT EXISTS t_erp_attachment (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    business_type         VARCHAR(64)   NOT NULL                 COMMENT '业务对象类型，由业务类型注册表校验；如PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，SHIPMENT=发货单，ADJUSTMENT_ORDER=库存调整单，OPENING_TASK=期初库存任务',
    business_id           BIGINT        NOT NULL                 COMMENT '业务对象ID',
    attachment_type       VARCHAR(32)   NOT NULL DEFAULT 'GENERAL' COMMENT '附件类型：GENERAL=普通附件，CONTRACT=合同，EVIDENCE=凭证/证据，INVOICE=发票',
    file_name             VARCHAR(256)  NOT NULL                 COMMENT '原文件名',
    object_key            VARCHAR(512)  NOT NULL                 COMMENT '对象存储键',
    content_type          VARCHAR(128)  NULL                     COMMENT 'MIME类型',
    file_size             BIGINT        NOT NULL DEFAULT 0       COMMENT '文件字节数',
    file_hash             VARCHAR(128)  NULL                     COMMENT '文件内容SHA-256哈希，十六进制',
    security_level        VARCHAR(16)   NOT NULL DEFAULT 'NORMAL' COMMENT '安全级别：NORMAL=普通，SENSITIVE=敏感',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_erp_attachment_business (tenant_id, business_type, business_id, create_time),
    KEY idx_erp_attachment_hash (tenant_id, file_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP附件元数据';

-- 3. 单据编号规则
CREATE TABLE IF NOT EXISTS t_erp_document_sequence (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    sequence_code         VARCHAR(64)   NOT NULL                 COMMENT '序列编码，由业务类型注册表校验；如PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，SHIPMENT=发货单，TRANSFER_ORDER=调拨单',
    prefix                VARCHAR(32)   NOT NULL                 COMMENT '单号前缀',
    date_pattern          VARCHAR(32)   NOT NULL DEFAULT 'yyyyMMdd' COMMENT '日期格式',
    serial_length         INT           NOT NULL DEFAULT 6       COMMENT '流水号长度',
    reset_period          VARCHAR(16)   NOT NULL DEFAULT 'DAY'   COMMENT '流水重置周期：NONE=不重置，DAY=按日，MONTH=按月，YEAR=按年',
    current_date_key      VARCHAR(16)   NULL                     COMMENT '当前流水周期标识',
    current_value         BIGINT        NOT NULL DEFAULT 0       COMMENT '最近已分配的流水值；下一条为current_value+1',
    version               INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    status                TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_document_sequence (tenant_id, sequence_code),
    KEY idx_erp_document_sequence_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP单据编号规则';

-- 4. 单据状态日志（只追加）
CREATE TABLE IF NOT EXISTS t_erp_document_status_log (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    business_type         VARCHAR(64)   NOT NULL                 COMMENT '业务对象类型：PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，SHIPMENT=发货单，TRANSFER_ORDER=调拨单，ADJUSTMENT_ORDER=库存调整单，INVENTORY_PERIOD=库存期间',
    business_id           BIGINT        NOT NULL                 COMMENT '业务对象ID',
    bill_no               VARCHAR(64)   NULL                     COMMENT '业务单号',
    from_status           VARCHAR(32)   NULL                     COMMENT '变更前状态码，中文含义随业务类型和状态字典确定',
    to_status             VARCHAR(32)   NOT NULL                 COMMENT '变更后状态码，中文含义随业务类型和状态字典确定',
    action_type           VARCHAR(32)   NOT NULL                 COMMENT '触发动作：SUBMIT=提交，APPROVE=审批，REJECT=驳回，CANCEL=取消，CLOSE=关闭，INTEGRATION=集成推进',
    operator_dept_id      BIGINT        NULL                     COMMENT '操作部门快照',
    source_type           VARCHAR(32)   NOT NULL DEFAULT 'USER'  COMMENT '操作来源：USER=用户，SYSTEM=系统任务，INTEGRATION=ERP-WMS集成',
    command_id            VARCHAR(64)   NULL                     COMMENT '关联命令ID',
    result_id             VARCHAR(64)   NULL                     COMMENT '关联结果ID',
    remark                VARCHAR(1000) NULL                     COMMENT '变更说明',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，日志禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_erp_status_log_business (tenant_id, business_type, business_id, create_time),
    KEY idx_erp_status_log_bill (tenant_id, bill_no, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP单据状态迁移只追加日志';

-- 5. 高风险审计事件（只追加）
CREATE TABLE IF NOT EXISTS t_erp_audit_event (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    event_type            VARCHAR(64)   NOT NULL                 COMMENT '审计事件类型：CONFIG=敏感配置变更，APPROVAL=高风险审批操作，DATA_EXPORT=敏感数据导出，INTEGRATION_REPLAY=集成消息重放，RISK_OVERRIDE=风险控制绕过',
    risk_level            VARCHAR(16)   NOT NULL DEFAULT 'NORMAL' COMMENT '风险级别：NORMAL=一般审计，HIGH=高风险，CRITICAL=严重风险',
    business_type         VARCHAR(64)   NULL                     COMMENT '业务对象类型：PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，INVENTORY=库存，PERMISSION=权限配置',
    business_id           BIGINT        NULL                     COMMENT '业务对象ID',
    bill_no               VARCHAR(64)   NULL                     COMMENT '业务单号',
    operator_dept_id      BIGINT        NULL                     COMMENT '操作部门快照',
    action_type           VARCHAR(64)   NOT NULL                 COMMENT '操作类型：CREATE=创建，UPDATE=修改，DELETE=删除，APPROVE=审批，EXPORT=导出，REPLAY=重放',
    before_json           JSON          NULL                     COMMENT '变更前数据',
    after_json            JSON          NULL                     COMMENT '变更后数据',
    result_status         VARCHAR(16)   NOT NULL                 COMMENT '操作结果：SUCCESS=成功，FAILED=失败',
    error_message         VARCHAR(1000) NULL                     COMMENT '失败原因',
    request_id            VARCHAR(64)   NULL                     COMMENT '请求ID',
    trace_id              VARCHAR(64)   NULL                     COMMENT '链路ID',
    client_ip             VARCHAR(64)   NULL                     COMMENT '客户端IP',
    user_agent            VARCHAR(512)  NULL                     COMMENT '客户端标识',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，审计事件禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_erp_audit_event_business (tenant_id, business_type, business_id, create_time),
    KEY idx_erp_audit_event_operator (tenant_id, create_uid, create_time),
    KEY idx_erp_audit_event_risk (tenant_id, risk_level, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP高风险操作只追加审计事件';

-- 6. 站内通知与待办
CREATE TABLE IF NOT EXISTS t_erp_notification (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    recipient_user_id     BIGINT        NOT NULL                 COMMENT '接收用户ID',
    notification_type     VARCHAR(64)   NOT NULL                 COMMENT '通知类型：APPROVAL=审批待办，DUE_DATE=交期提醒，STOCK=库存预警，INTEGRATION=集成异常，CREDIT=信用预警，SYSTEM=系统消息',
    title                 VARCHAR(256)  NOT NULL                 COMMENT '标题',
    content               VARCHAR(2000) NOT NULL                 COMMENT '内容',
    business_type         VARCHAR(64)   NULL                     COMMENT '关联业务类型：APPROVAL=审批，PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，STOCK=库存，INTEGRATION=集成',
    business_id           BIGINT        NULL                     COMMENT '关联业务ID',
    bill_no               VARCHAR(64)   NULL                     COMMENT '关联业务单号',
    severity              VARCHAR(16)   NOT NULL DEFAULT 'INFO'  COMMENT '严重级别：INFO=提示，WARN=警告，ERROR=错误',
    status                VARCHAR(16)   NOT NULL DEFAULT 'UNREAD' COMMENT '通知状态：UNREAD=未读，READ=已读，HANDLED=已处理，DISMISSED=已忽略',
    due_time              DATETIME(3)   NULL                     COMMENT '处理时限',
    handled_at            DATETIME(3)   NULL                     COMMENT '处理时间',
    dedup_key             VARCHAR(160)  NULL                     COMMENT '合并/去重键',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_notification_dedup (tenant_id, recipient_user_id, dedup_key, delete_time),
    KEY idx_erp_notification_inbox (tenant_id, recipient_user_id, status, create_time),
    KEY idx_erp_notification_business (tenant_id, business_type, business_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP站内通知和待办';

-- 7. ERP→WMS 命令/Outbox
CREATE TABLE IF NOT EXISTS t_erp_integration_command (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    command_id            VARCHAR(64)   NOT NULL                 COMMENT '命令幂等ID',
    command_type          VARCHAR(64)   NOT NULL                 COMMENT '命令类型：MASTER_UPSERT=主数据同步，PO_DISPATCH=采购单下发，SHIPMENT_DISPATCH=发货单下发，RETURN_DISPATCH=退货单下发，TRANSFER_DISPATCH=调拨下发，SALES_RESERVE=销售预留，SALES_RELEASE=销售释放，ADJUST_DISPATCH=库存调整下发',
    business_type         VARCHAR(64)   NOT NULL                 COMMENT '源业务类型：MASTER_DATA=主数据，PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，SHIPMENT=发货单，TRANSFER_ORDER=调拨单',
    business_id           BIGINT        NULL                     COMMENT '源业务ID',
    bill_no               VARCHAR(64)   NULL                     COMMENT '业务单号',
    schema_version        VARCHAR(16)   NOT NULL DEFAULT '1.0'   COMMENT '消息Schema版本',
    payload_json          JSON          NOT NULL                 COMMENT '命令报文',
    message_status        VARCHAR(32)   NOT NULL                 COMMENT '命令状态：PENDING=待发送，SENDING=发送中，ACCEPTED=WMS已受理等待异步结果，SUCCEEDED=命令已处理完成，FAILED=技术失败待重试，DEAD_LETTER=人工处理',
    retry_count           INT           NOT NULL DEFAULT 0       COMMENT '已重试次数',
    next_retry_at         DATETIME(3)   NULL                     COMMENT '下次重试时间',
    last_response_json    JSON          NULL                     COMMENT '最近响应',
    last_error_code       VARCHAR(64)   NULL                     COMMENT '最近错误码',
    last_error_message    VARCHAR(1000) NULL                     COMMENT '最近错误信息',
    trace_id              VARCHAR(64)   NULL                     COMMENT '链路ID',
    sent_at               DATETIME(3)   NULL                     COMMENT '最近发送时间',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，消息禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_command_id (tenant_id, command_id),
    KEY idx_erp_command_retry (tenant_id, message_status, next_retry_at),
    KEY idx_erp_command_business (tenant_id, business_type, business_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP-WMS命令与Outbox';

-- 8. WMS→ERP 结果/Inbox（只追加原始结果）
CREATE TABLE IF NOT EXISTS t_erp_integration_result (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    result_id             VARCHAR(64)   NOT NULL                 COMMENT '结果幂等ID',
    command_id            VARCHAR(64)   NULL                     COMMENT '关联命令ID',
    result_type           VARCHAR(64)   NOT NULL                 COMMENT '结果类型：RESERVE_RESULT=预留结果，RECEIPT_RESULT=收货结果，QC_RESULT=质检结果，PUTAWAY_RESULT=上架结果，SHIP_RESULT=发货结果，TRANSFER_RESULT=调拨结果，ADJUST_RESULT=调整结果',
    business_type         VARCHAR(64)   NULL                     COMMENT '投影业务类型：PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，SHIPMENT=发货单，TRANSFER_ORDER=调拨单，ADJUSTMENT_ORDER=库存调整单',
    business_id           BIGINT        NULL                     COMMENT '投影业务ID',
    bill_no               VARCHAR(64)   NULL                     COMMENT '源业务单号',
    schema_version        VARCHAR(16)   NOT NULL DEFAULT '1.0'   COMMENT '消息Schema版本',
    payload_json          JSON          NOT NULL                 COMMENT '原始结果报文',
    message_status        VARCHAR(32)   NOT NULL                 COMMENT '结果状态：RECEIVED=已接收，PROCESSING=处理中，APPLIED=已生效，FAILED=处理失败，IGNORED=已忽略',
    error_code            VARCHAR(64)   NULL                     COMMENT '处理错误码',
    error_message         VARCHAR(1000) NULL                     COMMENT '处理错误信息',
    trace_id              VARCHAR(64)   NULL                     COMMENT '链路ID',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，结果禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_result_id (tenant_id, result_id),
    KEY idx_erp_result_status (tenant_id, message_status, create_time),
    KEY idx_erp_result_command (tenant_id, command_id),
    KEY idx_erp_result_business (tenant_id, business_type, business_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP-WMS结果与Inbox原始报文';

-- 9. 稳定快照对账批次
CREATE TABLE IF NOT EXISTS t_erp_reconcile_batch (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    batch_no              VARCHAR(64)   NOT NULL                 COMMENT '对账批次号',
    warehouse_id          BIGINT        NOT NULL                 COMMENT '本次对账仓库ID',
    watermark             BIGINT        NOT NULL                 COMMENT '本次对账目标的WMS仓库库存水位',
    opening_task_id       BIGINT        NULL                     COMMENT '期初库存对账任务ID；日常库存对账为空',
    trigger_type          VARCHAR(16)   NOT NULL DEFAULT 'AUTO'  COMMENT '触发方式：AUTO=系统自动，MANUAL=人工触发',
    status                VARCHAR(32)   NOT NULL                 COMMENT '对账状态：PENDING=待执行，RUNNING=执行中，CONSISTENT=双方一致，DIFFERENT=存在差异，FAILED=执行失败，NO_STABLE_SNAPSHOT=无稳定快照',
    item_count            BIGINT        NOT NULL DEFAULT 0       COMMENT '本次比较的商品库存状态项数',
    diff_count            BIGINT        NOT NULL DEFAULT 0       COMMENT '差异数',
    started_at            DATETIME(3)   NOT NULL                 COMMENT '开始时间',
    failure_message       VARCHAR(1000) NULL                     COMMENT '失败原因',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，批次禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_reconcile_batch_no (tenant_id, batch_no),
    KEY idx_erp_reconcile_batch_status (tenant_id, status, started_at),
    KEY idx_erp_reconcile_batch_watermark (tenant_id, warehouse_id, watermark),
    KEY idx_erp_reconcile_batch_opening (tenant_id, opening_task_id, watermark)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP-WMS稳定快照对账批次';

-- 10. 库存数量对账差异与闭环
CREATE TABLE IF NOT EXISTS t_erp_reconcile_diff (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    batch_id              BIGINT        NOT NULL                 COMMENT '对账批次ID',
    goods_id              BIGINT        NOT NULL                 COMMENT '商品ID',
    quantity_type         VARCHAR(32)   NOT NULL                 COMMENT '库存数量类型：AVAILABLE=可用，RESERVED=预留，FROZEN=冻结/隔离，PENDING=待检待上架',
    erp_qty               DECIMAL(20,6) NOT NULL                 COMMENT 'ERP数量',
    wms_qty               DECIMAL(20,6) NOT NULL                 COMMENT 'WMS数量',
    status                VARCHAR(32)   NOT NULL DEFAULT 'OPEN'  COMMENT '差异状态：OPEN=待处理，ACKNOWLEDGED=已确认，RETRYING=处理中，RESOLVED=经后续对账验证已解决',
    owner_user_id         BIGINT        NULL                     COMMENT '责任人ID',
    owner_dept_id         BIGINT        NULL                     COMMENT '责任部门ID',
    due_time              DATETIME(3)   NULL                     COMMENT '处理时限',
    resolution_type       VARCHAR(32)   NULL                     COMMENT '解决方式：REPLAY=重放WMS原结果，ADJUSTMENT_ORDER=通过库存调整单修正',
    resolution_ref        VARCHAR(64)   NULL                     COMMENT '解决动作引用：REPLAY填写原result_id，ADJUSTMENT_ORDER填写调整单号',
    resolution_note       VARCHAR(1000) NULL                     COMMENT '处理说明',
    verified_batch_id     BIGINT        NULL                     COMMENT '验证差异已解决的后续对账批次ID',
    version               INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，差异禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_reconcile_diff (tenant_id, batch_id, goods_id, quantity_type),
    KEY idx_erp_reconcile_diff_status (tenant_id, status, due_time),
    KEY idx_erp_reconcile_diff_owner (tenant_id, owner_dept_id, owner_user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP-WMS仓库库存数量对账差异与闭环';
