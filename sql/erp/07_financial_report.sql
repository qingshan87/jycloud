-- =============================================================================
-- ERP Phase 1 07: 财务报表项目与科目取数规则
-- MySQL 8.0+ / utf8mb4 / InnoDB
-- =============================================================================

SET NAMES utf8mb4;

-- 1. 财务报表项目
CREATE TABLE IF NOT EXISTS t_erp_financial_report_item (
    id                BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    report_type       VARCHAR(32)   NOT NULL                 COMMENT '报表类型：BALANCE_SHEET=资产负债表，INCOME_STATEMENT=利润表',
    template_version  VARCHAR(32)   NOT NULL DEFAULT 'v1'   COMMENT '报表模板版本',
    item_code         VARCHAR(64)   NOT NULL                 COMMENT '报表项目编码，租户内同一报表唯一',
    item_name         VARCHAR(128)  NOT NULL                 COMMENT '报表项目名称',
    parent_id         BIGINT        NULL                     COMMENT '上级项目ID，一级项目为空',
    line_no           INT           NOT NULL                 COMMENT '报表展示顺序',
    item_kind         VARCHAR(32)   NOT NULL DEFAULT 'DETAIL' COMMENT '项目类型：DETAIL=明细取数项，SUBTOTAL=下级汇总项',
    item_category     VARCHAR(32)   NOT NULL                 COMMENT '项目分类：ASSET=资产，LIABILITY=负债，EQUITY=权益，REVENUE=收入，EXPENSE=费用，PROFIT=利润',
    display_sign      TINYINT       NOT NULL DEFAULT 1       COMMENT '展示方向：1=正数，-1=以负号显示',
    status            VARCHAR(32)   NOT NULL DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE=启用，INACTIVE=停用',
    remark            VARCHAR(1000) NULL                     COMMENT '备注',
    version           INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id         VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid        BIGINT        NULL                     COMMENT '创建人ID',
    create_time       DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid        BIGINT        NULL                     COMMENT '更新人ID',
    update_time       DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag       TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，已用于报表的项目只停用不删除',
    delete_time       DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid        BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_financial_report_item (tenant_id, report_type, template_version, item_code),
    KEY idx_erp_financial_report_item_parent (tenant_id, report_type, parent_id, line_no),
    KEY idx_erp_financial_report_item_status (tenant_id, report_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP财务报表项目';

-- 2. 财务报表项目科目取数规则
CREATE TABLE IF NOT EXISTS t_erp_financial_report_rule (
    id                BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    report_item_id    BIGINT        NOT NULL                 COMMENT '报表项目ID',
    subject_id        BIGINT        NOT NULL                 COMMENT '会计科目ID',
    value_type        VARCHAR(32)   NOT NULL                 COMMENT '取数类型：OPENING=期初，CLOSING=期末，PERIOD=本期发生，YTD=本年累计',
    amount_type       VARCHAR(32)   NOT NULL                 COMMENT '取数金额：DEBIT=借方，CREDIT=贷方，NET=借贷净额',
    sign              TINYINT       NOT NULL DEFAULT 1       COMMENT '取数方向：1=增加，-1=减少',
    effective_from    DATE          NULL                     COMMENT '规则生效开始日期',
    effective_to      DATE          NULL                     COMMENT '规则生效结束日期',
    remark            VARCHAR(1000) NULL                     COMMENT '备注',
    version           INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id         VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid        BIGINT        NULL                     COMMENT '创建人ID',
    create_time       DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid        BIGINT        NULL                     COMMENT '更新人ID',
    update_time       DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag       TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，已使用规则只停用不删除',
    delete_time       DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid        BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_financial_report_rule (tenant_id, report_item_id, subject_id, value_type, amount_type),
    KEY idx_erp_financial_report_rule_subject (tenant_id, subject_id),
    KEY idx_erp_financial_report_rule_item (tenant_id, report_item_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP财务报表项目取数规则';
