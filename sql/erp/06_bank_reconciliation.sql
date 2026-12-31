-- =============================================================================
-- ERP Phase 1 06: 银行账户、银行流水与银行对账
-- MySQL 8.0+ / utf8mb4 / InnoDB
-- =============================================================================

SET NAMES utf8mb4;

-- 1. 企业银行账户
CREATE TABLE IF NOT EXISTS t_erp_bank_account (
    id                BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    bank_account_code VARCHAR(64)   NOT NULL                 COMMENT '银行账户编码，租户内唯一',
    account_name      VARCHAR(128)  NOT NULL                 COMMENT '账户名称',
    bank_name         VARCHAR(128)  NOT NULL                 COMMENT '开户银行名称',
    account_no        VARCHAR(64)   NOT NULL                 COMMENT '银行账号，按字段权限展示或脱敏',
    ledger_subject_id BIGINT        NOT NULL                 COMMENT '银行存款核算科目ID，关联t_erp_account_subject.id',
    currency_code     VARCHAR(8)    NOT NULL DEFAULT 'CNY'   COMMENT '币种，阶段1只允许CNY',
    status            VARCHAR(32)   NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE=启用，INACTIVE=停用',
    remark            VARCHAR(1000) NULL                     COMMENT '备注',
    version           INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id         VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid        BIGINT        NULL                     COMMENT '创建人ID',
    create_time       DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid        BIGINT        NULL                     COMMENT '更新人ID',
    update_time       DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag       TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，已使用账户只停用不删除',
    delete_time       DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid        BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_bank_account_code (tenant_id, bank_account_code),
    KEY idx_erp_bank_account_subject (tenant_id, ledger_subject_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP企业银行账户';

-- 2. 银行对账单批次
CREATE TABLE IF NOT EXISTS t_erp_bank_statement (
    id                   BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    statement_no         VARCHAR(64)   NOT NULL                 COMMENT '导入批次号，租户内唯一',
    bank_account_id      BIGINT        NOT NULL                 COMMENT '银行账户ID',
    period               VARCHAR(8)    NOT NULL                 COMMENT '对账期间，YYYYMM',
    version_no           INT           NOT NULL DEFAULT 1       COMMENT '同账户同期间导入版本号',
    statement_date       DATE          NOT NULL                 COMMENT '银行出具或打印日期',
    opening_balance      DECIMAL(24,6) NOT NULL                 COMMENT '对账单期初余额',
    closing_balance      DECIMAL(24,6) NOT NULL                 COMMENT '对账单期末余额',
    source_type          VARCHAR(32)   NOT NULL DEFAULT 'IMPORT' COMMENT '来源：IMPORT=文件导入，MANUAL=手工录入',
    attachment_id        BIGINT        NULL                     COMMENT '原始对账单附件ID，关联t_erp_attachment.id',
    row_count            INT           NOT NULL DEFAULT 0       COMMENT '导入明细行数',
    status               VARCHAR(32)   NOT NULL DEFAULT 'IMPORTED' COMMENT '状态：IMPORTED=已导入，RECONCILING=对账中，CLOSED=已归档关闭',
    remark               VARCHAR(1000) NULL                     COMMENT '备注',
    version              INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id            VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid           BIGINT        NULL                     COMMENT '导入或创建人ID',
    create_time          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid           BIGINT        NULL                     COMMENT '更新人ID',
    update_time          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag          TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，已参与对账的对账单禁止删除',
    delete_time          DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid           BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_bank_statement_no (tenant_id, statement_no),
    UNIQUE KEY uk_erp_bank_statement_version (tenant_id, bank_account_id, period, version_no),
    KEY idx_erp_bank_statement_account (tenant_id, bank_account_id, period, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP银行对账单批次';

-- 3. 银行流水明细
CREATE TABLE IF NOT EXISTS t_erp_bank_statement_line (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    statement_id          BIGINT        NOT NULL                 COMMENT '对账单批次ID',
    bank_account_id       BIGINT        NOT NULL                 COMMENT '银行账户ID',
    bank_serial_no        VARCHAR(128)  NOT NULL                 COMMENT '银行交易流水号，账户内唯一',
    transaction_date      DATE          NOT NULL                 COMMENT '银行记账日期',
    direction             VARCHAR(8)    NOT NULL                 COMMENT '资金方向：IN=收入，OUT=支出',
    amount                DECIMAL(24,6) NOT NULL                 COMMENT '交易金额，始终为正',
    balance_after         DECIMAL(24,6) NULL                     COMMENT '银行交易后余额，银行未提供时为空',
    currency_code         VARCHAR(8)    NOT NULL DEFAULT 'CNY'   COMMENT '币种，阶段1只允许CNY',
    counterparty_name     VARCHAR(256)  NULL                     COMMENT '对方户名',
    counterparty_account  VARCHAR(64)   NULL                     COMMENT '对方账号，按字段权限展示或脱敏',
    summary               VARCHAR(512)  NULL                     COMMENT '银行摘要或用途',
    matched_amount        DECIMAL(24,6) NOT NULL DEFAULT 0       COMMENT '累计有效匹配金额',
    match_status          VARCHAR(32)   NOT NULL DEFAULT 'UNMATCHED' COMMENT '状态：UNMATCHED=未匹配，PARTIAL=部分匹配，MATCHED=已匹配，IGNORED=已确认无需匹配',
    remark                VARCHAR(1000) NULL                     COMMENT '备注',
    version               INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，银行流水禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_bank_statement_line_serial (tenant_id, bank_account_id, bank_serial_no),
    KEY idx_erp_bank_statement_line_statement (tenant_id, statement_id, transaction_date),
    KEY idx_erp_bank_statement_line_match (tenant_id, bank_account_id, match_status, transaction_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP银行流水明细';

-- 4. 银行对账
CREATE TABLE IF NOT EXISTS t_erp_bank_reconciliation (
    id                              BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    reconciliation_no               VARCHAR(64)   NOT NULL                 COMMENT '对账号，租户内唯一',
    bank_account_id                 BIGINT        NOT NULL                 COMMENT '银行账户ID',
    period                          VARCHAR(8)    NOT NULL                 COMMENT '对账期间，YYYYMM',
    statement_id                    BIGINT        NULL                     COMMENT '采用的银行对账单批次ID',
    status                          VARCHAR(32)   NOT NULL DEFAULT 'OPEN'  COMMENT '状态：OPEN=未开始，IN_PROGRESS=对账中，CLOSED=已关闭，REOPENED=已重开',
    statement_opening_balance       DECIMAL(24,6) NULL                     COMMENT '银行对账单期初余额',
    statement_closing_balance       DECIMAL(24,6) NULL                     COMMENT '银行对账单期末余额',
    book_opening_balance            DECIMAL(24,6) NULL                     COMMENT '企业银行账期初余额',
    book_closing_balance            DECIMAL(24,6) NULL                     COMMENT '企业银行账期末余额',
    enterprise_known_bank_unknown_in DECIMAL(24,6) NOT NULL DEFAULT 0      COMMENT '企业已记银行未记-收入增加项',
    enterprise_known_bank_unknown_out DECIMAL(24,6) NOT NULL DEFAULT 0     COMMENT '企业已记银行未记-支出减少项',
    bank_known_enterprise_unknown_in DECIMAL(24,6) NOT NULL DEFAULT 0      COMMENT '银行已记企业未记-收入增加项',
    bank_known_enterprise_unknown_out DECIMAL(24,6) NOT NULL DEFAULT 0     COMMENT '银行已记企业未记-支出减少项',
    adjusted_statement_balance      DECIMAL(24,6) NULL                     COMMENT '调节后的银行对账单余额',
    adjusted_book_balance           DECIMAL(24,6) NULL                     COMMENT '调节后的企业银行账余额',
    difference_amount               DECIMAL(24,6) NULL                     COMMENT '两侧调节后差额，关闭时必须为0',
    closed_uid                      BIGINT        NULL                     COMMENT '关闭人ID',
    closed_time                     DATETIME(3)   NULL                     COMMENT '关闭时间',
    remark                          VARCHAR(1000) NULL                     COMMENT '备注或未达账项说明',
    version                         INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id                       VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid                      BIGINT        NULL                     COMMENT '创建人ID',
    create_time                     DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid                      BIGINT        NULL                     COMMENT '更新人ID',
    update_time                     DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag                     TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，对账记录禁止删除',
    delete_time                     DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid                      BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_bank_reconciliation_no (tenant_id, reconciliation_no),
    UNIQUE KEY uk_erp_bank_reconciliation_period (tenant_id, bank_account_id, period),
    KEY idx_erp_bank_reconciliation_status (tenant_id, bank_account_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP银行对账';

-- 5. 银行流水与账面收付款匹配
CREATE TABLE IF NOT EXISTS t_erp_bank_reconciliation_match (
    id                BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    reconciliation_id BIGINT        NOT NULL                 COMMENT '银行对账ID',
    statement_line_id BIGINT        NOT NULL                 COMMENT '银行流水明细ID',
    target_type       VARCHAR(32)   NOT NULL                 COMMENT '账面目标类型：RECEIPT=收款单，PAYMENT=付款单',
    target_id         BIGINT        NOT NULL                 COMMENT '收款单或付款单ID',
    match_amount      DECIMAL(24,6) NOT NULL                 COMMENT '本次匹配金额，始终为正',
    match_type        VARCHAR(32)   NOT NULL DEFAULT 'MATCH' COMMENT 'MATCH=人工匹配，AUTO=自动匹配，REVERSE=撤销原匹配',
    status            VARCHAR(32)   NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE=有效，REVERSED=已撤销',
    reversed_match_id BIGINT        NULL                     COMMENT '撤销记录引用的原匹配行ID',
    occurred_time     DATETIME(3)   NOT NULL                 COMMENT '匹配或撤销发生时间',
    version           INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id         VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid        BIGINT        NULL                     COMMENT '操作人ID',
    create_time       DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid        BIGINT        NULL                     COMMENT '更新人ID',
    update_time       DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag       TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，匹配记录禁止删除',
    delete_time       DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid        BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_bank_match_reversal (tenant_id, reversed_match_id),
    KEY idx_erp_bank_match_reconciliation (tenant_id, reconciliation_id, status),
    KEY idx_erp_bank_match_statement_line (tenant_id, statement_line_id, status),
    KEY idx_erp_bank_match_target (tenant_id, target_type, target_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP银行对账匹配';
