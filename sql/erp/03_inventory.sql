-- =============================================================================
-- ERP P0 03: 库存余额、流水、调拨、盘点、损益、期初与期间
-- MySQL 8.0+ / utf8mb4 / InnoDB
-- =============================================================================

SET NAMES utf8mb4;

-- 1. 仓库 × 商品汇总余额
CREATE TABLE IF NOT EXISTS t_erp_inventory_balance (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    warehouse_id        BIGINT        NOT NULL                 COMMENT '仓库ID',
    goods_id            BIGINT        NOT NULL                 COMMENT '商品ID',
    on_hand_qty         DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '在库量',
    available_qty       DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '可用量',
    reserved_qty        DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '预留量',
    frozen_qty          DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '冻结/隔离量',
    pending_qty         DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '待检待上架量',
    last_flow_id        BIGINT        NULL                     COMMENT '最近库存流水ID',
    version             INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，库存余额禁止删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_inventory_balance (tenant_id, warehouse_id, goods_id),
    KEY idx_erp_inventory_balance_warehouse (tenant_id, warehouse_id, update_time),
    KEY idx_erp_inventory_balance_goods (tenant_id, goods_id, warehouse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP仓库商品汇总库存余额';

-- 2. 库存变动流水（只追加）
CREATE TABLE IF NOT EXISTS t_erp_inventory_flow (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    idempotency_key       VARCHAR(160)  NOT NULL                 COMMENT '库存流水幂等键',
    dept_id               BIGINT        NOT NULL                 COMMENT '数据归属部门快照，默认取业务单据归属部门',
    warehouse_id          BIGINT        NOT NULL                 COMMENT '仓库ID',
    goods_id              BIGINT        NOT NULL                 COMMENT '商品ID',
    quantity_type         VARCHAR(32)   NOT NULL                 COMMENT '数量类型：ON_HAND=在库，AVAILABLE=可用，RESERVED=预留，FROZEN=冻结/隔离，PENDING=待检待上架，TRANSFER_IN_TRANSIT=调拨在途',
    flow_type             VARCHAR(32)   NOT NULL                 COMMENT '流水类型：INBOUND=入库，OUTBOUND=出库，RESERVE=预留，RELEASE=释放，FREEZE=冻结，UNFREEZE=解冻，TRANSFER=调拨，ADJUST=调整，OPENING=期初',
    delta_qty             DECIMAL(20,6) NOT NULL                 COMMENT '数量变化，正负均可',
    before_qty            DECIMAL(20,6) NOT NULL                 COMMENT '变动前数量',
    after_qty             DECIMAL(20,6) NOT NULL                 COMMENT '变动后数量',
    business_type         VARCHAR(64)   NOT NULL                 COMMENT '业务单据类型：PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，TRANSFER_ORDER=调拨单，ADJUSTMENT_ORDER=库存调整单，OPENING_TASK=期初任务',
    business_id           BIGINT        NULL                     COMMENT '业务单据ID',
    business_line_id      BIGINT        NULL                     COMMENT '业务单据行ID',
    bill_no               VARCHAR(64)   NULL                     COMMENT '业务单号',
    source_command_id     VARCHAR(64)   NULL                     COMMENT '关联ERP命令ID',
    source_result_id      VARCHAR(64)   NULL                     COMMENT '关联WMS结果ID',
    source_watermark      BIGINT        NULL                     COMMENT 'WMS生成的来源仓库库存水位，非WMS来源为空',
    occur_time            DATETIME(3)   NOT NULL                 COMMENT '业务发生时间',
    remark                VARCHAR(1000) NULL                     COMMENT '备注',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，流水禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_inventory_flow_idem (tenant_id, idempotency_key),
    KEY idx_erp_inventory_flow_stock (tenant_id, warehouse_id, goods_id, occur_time),
    KEY idx_erp_inventory_flow_scope (tenant_id, dept_id, occur_time),
    KEY idx_erp_inventory_flow_business (tenant_id, business_type, business_id, occur_time),
    KEY idx_erp_inventory_flow_result (tenant_id, source_result_id),
    KEY idx_erp_inventory_flow_watermark (tenant_id, warehouse_id, source_watermark)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP库存变动只追加流水';

-- 3. 采购/调拨在途余额
CREATE TABLE IF NOT EXISTS t_erp_transit_balance (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    dept_id               BIGINT        NOT NULL                 COMMENT '数据归属部门快照，默认继承来源单据',
    source_type           VARCHAR(32)   NOT NULL                 COMMENT '来源单据类型：PURCHASE_ORDER=采购订单，TRANSFER_ORDER=调拨单',
    source_line_id        BIGINT        NOT NULL                 COMMENT '来源单据行ID',
    source_warehouse_id   BIGINT        NULL                     COMMENT '调拨源仓；采购在途为空',
    target_warehouse_id   BIGINT        NOT NULL                 COMMENT '目标仓库ID',
    goods_id              BIGINT        NOT NULL                 COMMENT '商品ID',
    scheduled_qty         DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '计划在途数量',
    in_transit_qty        DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '当前在途数量',
    received_qty          DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '累计收货数量',
    closed_qty            DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '累计关闭/取消数量',
    status                VARCHAR(32)   NOT NULL                 COMMENT '在途状态：OPEN=待执行，PARTIAL=部分完成，COMPLETED=已完成，CLOSED=已关闭，CANCELLED=已取消',
    version               INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，业务记录禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_transit_balance_source (tenant_id, source_type, source_line_id),
    KEY idx_erp_transit_balance_list (tenant_id, source_type, status, target_warehouse_id, goods_id),
    KEY idx_erp_transit_balance_scope (tenant_id, dept_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP采购/调拨在途余额';

-- 4. 跨仓调拨单
CREATE TABLE IF NOT EXISTS t_erp_transfer_order (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    bill_no               VARCHAR(64)   NOT NULL                 COMMENT '调拨单号',
    dept_id               BIGINT        NOT NULL                 COMMENT '数据归属部门快照，默认取创建人所属部门',
    source_warehouse_id   BIGINT        NOT NULL                 COMMENT '源仓库ID',
    target_warehouse_id   BIGINT        NOT NULL                 COMMENT '目标仓库ID',
    reason_code           VARCHAR(64)   NULL                     COMMENT '调拨原因字典编码，中文名称由原因字典维护',
    reason_text           VARCHAR(1000) NULL                     COMMENT '调拨原因',
    status                VARCHAR(32)   NOT NULL                 COMMENT '调拨状态：DRAFT=草稿，SUBMITTED=已提交，APPROVING=审批中，APPROVED=已审批，RESERVING=预留中，DISPATCHING=下发中，SENT=已下发，DISPATCHED=源仓已调出，PARTIAL_RECEIVED=目标仓部分收货，RECEIVED=目标仓收货完成，COMPLETED=已完成，CLOSED=已关闭，REJECTED=已驳回，CANCELLED=已取消',
    wms_bill_no           VARCHAR(64)   NULL                     COMMENT 'WMS侧业务单号',
    version               INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，业务单据禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_transfer_order_no (tenant_id, bill_no),
    KEY idx_erp_transfer_order_list (tenant_id, status, source_warehouse_id, target_warehouse_id),
    KEY idx_erp_transfer_order_scope (tenant_id, dept_id, status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP跨仓调拨单头';

-- 5. 跨仓调拨行
CREATE TABLE IF NOT EXISTS t_erp_transfer_order_line (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    transfer_id           BIGINT        NOT NULL                 COMMENT '调拨单ID',
    line_no               INT           NOT NULL                 COMMENT '行号',
    goods_id              BIGINT        NOT NULL                 COMMENT '商品ID',
    goods_code_snapshot   VARCHAR(64)   NOT NULL                 COMMENT '商品编码快照',
    goods_uom_id          BIGINT        NOT NULL                 COMMENT '调拨商品包装单位ID，关联t_erp_goods_uom.id',
    input_qty             DECIMAL(20,6) NOT NULL                 COMMENT '申请调拨录入数量',
    conversion_factor     DECIMAL(20,6) NOT NULL                 COMMENT '到基本单位换算系数',
    requested_qty         DECIMAL(20,6) NOT NULL                 COMMENT '申请调拨数量，基本单位',
    reserved_qty          DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '已预留数量',
    dispatched_qty        DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '源仓累计调出数量',
    received_qty          DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '目标仓累计收货数量',
    putaway_qty           DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '目标仓累计上架数量',
    line_status           VARCHAR(32)   NOT NULL DEFAULT 'OPEN'  COMMENT '调拨行状态：OPEN=待执行，RESERVED=已预留，DISPATCHED=已调出，PARTIAL_RECEIVED=部分收货，RECEIVED=已收货，COMPLETED=已完成，CLOSED=已关闭，CANCELLED=已取消',
    version               INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，业务单据禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_transfer_order_line (tenant_id, transfer_id, line_no),
    KEY idx_erp_transfer_order_line_goods (tenant_id, goods_id, line_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP跨仓调拨单行';

-- 6. 库存调整审批单
CREATE TABLE IF NOT EXISTS t_erp_adjustment_order (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    adjust_no             VARCHAR(64)   NOT NULL                 COMMENT '调整单号',
    dept_id               BIGINT        NOT NULL                 COMMENT '数据归属部门快照，默认取提交部门',
    source_type           VARCHAR(32)   NOT NULL                 COMMENT '来源类型：WMS_COUNT=WMS盘点差异，WMS_ADJUSTMENT=WMS调整申请，MANUAL=ERP人工调整',
    source_id             BIGINT        NULL                     COMMENT 'WMS盘点单或调整申请ID',
    warehouse_id          BIGINT        NOT NULL                 COMMENT '仓库ID',
    threshold_ratio       DECIMAL(9,6)  NULL                     COMMENT '盘点差异复核阈值；非盘点调整为NULL',
    status                VARCHAR(32)   NOT NULL                 COMMENT '调整状态：DRAFT=草稿，WMS_SUBMITTED=WMS已提交，ERP_PENDING_APPROVAL=ERP待审批，APPROVED=ERP已批准，REJECTED=ERP已驳回，WMS_EXECUTING=WMS执行中，WMS_COMPLETED=WMS执行完成，ERP_POSTED=ERP已记账，EXECUTION_FAILED=执行失败，CLOSED=已关闭',
    version               INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，业务单据禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_adjust_no (tenant_id, adjust_no),
    KEY idx_erp_adjust_list (tenant_id, warehouse_id, status, create_time),
    KEY idx_erp_adjust_scope (tenant_id, dept_id, status, create_time),
    KEY idx_erp_adjust_source (tenant_id, source_type, source_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP库存调整审批单头';

-- 7. 库存调整审批行
CREATE TABLE IF NOT EXISTS t_erp_adjustment_order_line (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    adjust_id             BIGINT        NOT NULL                 COMMENT '调整单ID',
    line_no               INT           NOT NULL                 COMMENT '行号',
    source_line_id        BIGINT        NULL                     COMMENT 'WMS源单据行ID；人工调整时为空',
    goods_id              BIGINT        NOT NULL                 COMMENT '商品ID',
    batch_no              VARCHAR(128)  NULL                     COMMENT '批次号',
    quantity_type         VARCHAR(32)   NOT NULL                 COMMENT '目标数量类型：AVAILABLE=可用，FROZEN=冻结/隔离，PENDING=待检待上架',
    book_qty              DECIMAL(20,6) NULL                     COMMENT '盘点账面数量；非盘点调整为NULL',
    actual_qty            DECIMAL(20,6) NULL                     COMMENT '盘点实盘数量；非盘点调整为NULL',
    adjusted_qty          DECIMAL(20,6) NOT NULL                 COMMENT '调整数量，正负均可',
    reason_code           VARCHAR(64)   NOT NULL                 COMMENT '行调整原因字典编码，中文名称由原因字典维护',
    reason_text           VARCHAR(1000) NULL                     COMMENT '行调整原因说明',
    review_required       TINYINT       NOT NULL DEFAULT 0       COMMENT '是否需要复核 1是 0否；非盘点调整为0',
    line_status           VARCHAR(32)   NOT NULL                 COMMENT '调整行状态：PENDING=待审批，APPROVED=已批准，REJECTED=已驳回，EXECUTING=执行中，COMPLETED=已完成，FAILED=执行失败',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，业务记录禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_adjust_line (tenant_id, adjust_id, line_no),
    KEY idx_erp_adjust_line_goods (tenant_id, goods_id, line_status),
    KEY idx_erp_adjust_line_source (tenant_id, source_line_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP库存调整审批单行';

-- 8. 期初库存任务
CREATE TABLE IF NOT EXISTS t_erp_opening_task (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    task_no               VARCHAR(64)   NOT NULL                 COMMENT '期初任务号',
    dept_id               BIGINT        NOT NULL                 COMMENT '数据归属部门快照，默认取发起部门',
    warehouse_id          BIGINT        NOT NULL                 COMMENT '仓库ID',
    baseline_time         DATETIME(3)   NOT NULL                 COMMENT '期初基准时间',
    source_system         VARCHAR(64)   NULL                     COMMENT '来源系统/文件',
    status                VARCHAR(32)   NOT NULL                 COMMENT '期初任务状态：DRAFT=草稿，IMPORTING=导入中，PENDING_APPROVAL=待审批，APPROVED=已批准，ENABLED=已启用，REJECTED=已驳回，FAILED=失败',
    version               INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，业务单据禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_opening_task_no (tenant_id, task_no),
    KEY idx_erp_opening_task_warehouse (tenant_id, warehouse_id, status),
    KEY idx_erp_opening_task_scope (tenant_id, dept_id, status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP期初库存任务';

-- 9. 期初库存明细
CREATE TABLE IF NOT EXISTS t_erp_opening_task_line (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    task_id               BIGINT        NOT NULL                 COMMENT '期初任务ID',
    line_no               INT           NOT NULL                 COMMENT '导入行号',
    goods_id              BIGINT        NOT NULL                 COMMENT '商品ID',
    quantity_type         VARCHAR(32)   NOT NULL                 COMMENT '期初库存状态：AVAILABLE=可用，FROZEN=冻结/隔离，PENDING=待检待上架',
    opening_qty           DECIMAL(20,6) NOT NULL                 COMMENT '期初数量',
    source_ref            VARCHAR(256)  NULL                     COMMENT '来源文件行/旧系统标识',
    line_status           VARCHAR(32)   NOT NULL                 COMMENT '期初行状态：IMPORTED=已导入，VALIDATED=校验通过，INVALID=校验失败，APPROVED=已批准，ENABLED=已启用',
    error_message         VARCHAR(1000) NULL                     COMMENT '校验错误',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，业务记录禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_opening_task_line (tenant_id, task_id, line_no),
    UNIQUE KEY uk_erp_opening_task_line_stock (tenant_id, task_id, goods_id, quantity_type, delete_time),
    KEY idx_erp_opening_task_line_goods (tenant_id, goods_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP期初库存明细';

-- 10. 库存期间
CREATE TABLE IF NOT EXISTS t_erp_inventory_period (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    warehouse_id          BIGINT        NOT NULL                 COMMENT '仓库ID',
    period_code           VARCHAR(16)   NOT NULL                 COMMENT '期间，如 2026-12',
    period_start          DATE          NOT NULL                 COMMENT '期间开始日期',
    period_end            DATE          NOT NULL                 COMMENT '期间结束日期',
    status                VARCHAR(32)   NOT NULL                 COMMENT '期间状态：OPEN=开放，CLOSING=关闭检查中，CLOSED=已关闭，REOPENED=已重新打开',
    close_watermark       BIGINT        NULL                     COMMENT '关闭时对应的WMS仓库库存水位',
    version               INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，期间记录禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_inventory_period (tenant_id, warehouse_id, period_code),
    KEY idx_erp_inventory_period_status (tenant_id, status, period_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP库存核算期间';

-- 11. ERP库存投影游标
CREATE TABLE IF NOT EXISTS t_erp_inventory_projection_cursor (
    id                    BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    warehouse_id          BIGINT        NOT NULL                 COMMENT '仓库ID',
    applied_watermark     BIGINT        NOT NULL DEFAULT 0       COMMENT 'ERP已连续应用的WMS仓库库存水位，0=尚未应用任何WMS库存事件',
    version               INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id             VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid            BIGINT        NULL                     COMMENT '创建人ID',
    create_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid            BIGINT        NULL                     COMMENT '更新人ID',
    update_time           DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag           TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，游标记录禁止删除',
    delete_time           DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid            BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_inventory_projection_cursor (tenant_id, warehouse_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP仓库库存投影追平游标';
