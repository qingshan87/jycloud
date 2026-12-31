-- =============================================================================
-- ERP P0 01: 权限、审批与主数据
-- MySQL 8.0+ / utf8mb4 / InnoDB
-- 主键由应用侧雪花算法生成，不使用 AUTO_INCREMENT 和数据库外键。
-- =============================================================================

SET NAMES utf8mb4;

-- 1. 业务资源授权
CREATE TABLE IF NOT EXISTS t_erp_resource_grant (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    subject_type        VARCHAR(16)   NOT NULL                 COMMENT '主体类型：USER=用户，ROLE=角色',
    subject_id          BIGINT        NOT NULL                 COMMENT '用户或角色ID',
    resource_type       VARCHAR(32)   NOT NULL                 COMMENT '资源类型：WAREHOUSE=仓库，CUSTOMER=客户，SUPPLIER=供应商，ITEM_CATEGORY=商品分类',
    resource_scope      VARCHAR(16)   NOT NULL                 COMMENT '资源范围：ALL=该类型全部资源，ASSIGNED=指定资源',
    resource_id         BIGINT        NULL                     COMMENT '具体资源ID；resource_scope=ASSIGNED时必填，ALL时为空',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    valid_from          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '生效时间',
    valid_to            DATETIME(3)   NULL                     COMMENT '失效时间',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_resource_grant (
        tenant_id, subject_type, subject_id, resource_type, resource_scope, resource_id, valid_from, delete_time
    ),
    KEY idx_erp_resource_grant_lookup (
        tenant_id, subject_type, subject_id, resource_type, resource_scope, status
    ),
    KEY idx_erp_resource_grant_resource (tenant_id, resource_type, resource_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP业务资源授权';

-- 2. 字段级权限
CREATE TABLE IF NOT EXISTS t_erp_field_permission (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    subject_type        VARCHAR(16)   NOT NULL                 COMMENT '主体类型：USER=用户，ROLE=角色',
    subject_id          BIGINT        NOT NULL                 COMMENT '用户或角色ID',
    business_type       VARCHAR(64)   NOT NULL                 COMMENT '业务对象类型：PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，SHIPMENT=发货单，CUSTOMER=客户，SUPPLIER=供应商',
    field_code          VARCHAR(64)   NOT NULL                 COMMENT '字段编码',
    permission_mode     VARCHAR(16)   NOT NULL                 COMMENT '字段访问状态：ALLOW=可访问原始值，DENY=不可访问，MASK=仅可脱敏查看且不可编辑',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    valid_from          DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '生效时间',
    valid_to            DATETIME(3)   NULL                     COMMENT '失效时间',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_field_permission (
        tenant_id, subject_type, subject_id, business_type, field_code, valid_from, delete_time
    ),
    KEY idx_erp_field_permission_lookup (
        tenant_id, subject_type, subject_id, business_type, field_code, status
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP字段访问规则';

-- 3. 审批规则
CREATE TABLE IF NOT EXISTS t_erp_approval_rule (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    business_type       VARCHAR(64)   NOT NULL                 COMMENT '业务类型：PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，TRANSFER_ORDER=调拨单，PURCHASE_RETURN=采购退货，SALES_RETURN=销售退货，PRICE_RULE=价格规则',
    rule_name           VARCHAR(128)  NOT NULL                 COMMENT '规则名称',
    priority            INT           NOT NULL DEFAULT 100     COMMENT '匹配优先级，数值越小越优先',
    condition_json      JSON          NULL                     COMMENT '金额/部门/仓库/分类等匹配条件',
    status              TINYINT       NOT NULL DEFAULT 0       COMMENT '状态 1启用 0停用',
    version             INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_approval_rule_priority (
        tenant_id, business_type, priority, delete_time
    ),
    KEY idx_erp_approval_rule_match (
        tenant_id, business_type, priority, status
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP审批规则';

-- 4. 审批规则节点
CREATE TABLE IF NOT EXISTS t_erp_approval_rule_node (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    rule_id             BIGINT        NOT NULL                 COMMENT '审批规则ID',
    node_no             INT           NOT NULL                 COMMENT '节点序号',
    node_name           VARCHAR(64)   NOT NULL                 COMMENT '节点名称',
    approver_type       VARCHAR(32)   NOT NULL                 COMMENT '审批人类型：USER=指定用户，ROLE=指定角色，DEPT_MANAGER=部门负责人',
    approver_value      JSON          NOT NULL                 COMMENT '审批人配置JSON数组：用户或角色ID；部门负责人可为空数组',
    approval_mode       VARCHAR(16)   NOT NULL DEFAULT 'ANY'   COMMENT '同级审批方式：ANY=任一人通过，ALL=全部人员通过',
    node_condition_json JSON          NULL                     COMMENT '节点条件',
    timeout_hours       INT           NOT NULL DEFAULT 0       COMMENT '超时小时数：0=未设置超时，正整数=节点激活后允许处理的小时数',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_approval_rule_node (rule_id, node_no, delete_time),
    KEY idx_erp_approval_rule_node_rule (tenant_id, rule_id, node_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP审批规则节点';

-- 5. 审批实例
CREATE TABLE IF NOT EXISTS t_erp_approval_instance (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    business_type       VARCHAR(64)   NOT NULL                 COMMENT '业务类型：PURCHASE_ORDER=采购订单，SALES_ORDER=销售订单，TRANSFER_ORDER=调拨单，PURCHASE_RETURN=采购退货，SALES_RETURN=销售退货，PRICE_RULE=价格规则',
    business_id         BIGINT        NOT NULL                 COMMENT '业务单据ID',
    attempt_no          INT           NOT NULL DEFAULT 1       COMMENT '审批轮次，驳回后重新提交递增',
    rule_id             BIGINT        NOT NULL                 COMMENT '匹配规则ID',
    rule_snapshot_json  JSON          NOT NULL                 COMMENT '提交时的完整规则快照：规则头、条件、节点和审批人配置',
    dept_id             BIGINT        NOT NULL                 COMMENT '提交时数据归属部门快照',
    current_node_no     INT           NULL                     COMMENT '当前节点序号',
    status              VARCHAR(32)   NOT NULL                 COMMENT '审批状态：APPROVING=审批中，APPROVED=已通过，REJECTED=已驳回并退回提交人，CANCELLED=已取消',
    finished_at         DATETIME(3)   NULL                     COMMENT '完成时间',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_approval_instance_attempt (tenant_id, business_type, business_id, attempt_no),
    KEY idx_erp_approval_instance_business (tenant_id, business_type, business_id, create_time),
    KEY idx_erp_approval_instance_rule (tenant_id, rule_id, status),
    KEY idx_erp_approval_instance_status (tenant_id, status, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP审批实例';

-- 6. 审批待办
CREATE TABLE IF NOT EXISTS t_erp_approval_task (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    instance_id         BIGINT        NOT NULL                 COMMENT '审批实例ID',
    node_no             INT           NOT NULL                 COMMENT '审批节点序号',
    assignee_user_id    BIGINT        NOT NULL                 COMMENT '实际审批人用户ID，在节点激活时由用户、角色或部门负责人解析并固化',
    status              VARCHAR(16)   NOT NULL                 COMMENT '待办状态：PENDING=待审批，APPROVED=已通过，REJECTED=已驳回，CANCELLED=已取消；超过due_time仍为PENDING并由due_time派生逾期状态',
    due_time            DATETIME(3)   NULL                     COMMENT '审批截止时间',
    completed_at        DATETIME(3)   NULL                     COMMENT '完成时间',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_approval_task_assignee (tenant_id, instance_id, node_no, assignee_user_id),
    KEY idx_erp_approval_task_assignee (tenant_id, assignee_user_id, status, create_time),
    KEY idx_erp_approval_task_instance (tenant_id, instance_id, node_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP审批待办';

-- 7. 审批动作（只追加）
CREATE TABLE IF NOT EXISTS t_erp_approval_action (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    instance_id         BIGINT        NOT NULL                 COMMENT '审批实例ID',
    task_id             BIGINT        NULL                     COMMENT '审批任务ID',
    node_no             INT           NOT NULL                 COMMENT '审批节点序号',
    operator_dept_id    BIGINT        NULL                     COMMENT '操作人部门快照',
    action_type         VARCHAR(16)   NOT NULL                 COMMENT '审批动作：APPROVE=通过，REJECT=驳回并退回提交人，TRANSFER=转审，WITHDRAW=撤回',
    opinion             VARCHAR(1000) NULL                     COMMENT '审批意见',
    from_status         VARCHAR(32)   NOT NULL                 COMMENT '操作前状态',
    to_status           VARCHAR(32)   NOT NULL                 COMMENT '操作后状态',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记，业务上禁止删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_erp_approval_action_instance (tenant_id, instance_id, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP审批动作只追加记录';

-- 8. 商品/SKU
CREATE TABLE IF NOT EXISTS t_erp_goods (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    goods_code          VARCHAR(64)   NOT NULL                 COMMENT '商品/SKU编码，租户内唯一',
    goods_name          VARCHAR(256)  NOT NULL                 COMMENT '商品名称',
    spu_code            VARCHAR(64)   NULL                     COMMENT '商品分组/SPU编码',
    category_id         BIGINT        NULL                     COMMENT '商品分类ID',
    brand_name          VARCHAR(128)  NULL                     COMMENT '品牌',
    specification       VARCHAR(256)  NULL                     COMMENT '规格型号展示文本，不参与计算',
    length_value        DECIMAL(18,4) NULL                     COMMENT '基本单位长度数值',
    width_value         DECIMAL(18,4) NULL                     COMMENT '基本单位宽度数值',
    height_value        DECIMAL(18,4) NULL                     COMMENT '基本单位高度数值',
    dimension_unit      VARCHAR(16)   NULL                     COMMENT '尺寸单位：MM=毫米，CM=厘米，M=米',
    weight_value        DECIMAL(18,4) NULL                     COMMENT '基本单位重量数值',
    weight_unit         VARCHAR(16)   NULL                     COMMENT '重量单位：G=克，KG=千克，TON=吨',
    volume_value        DECIMAL(18,4) NULL                     COMMENT '基本单位体积数值',
    volume_unit         VARCHAR(16)   NULL                     COMMENT '体积单位：CM3=立方厘米，L=升，M3=立方米',
    base_uom_id         BIGINT        NOT NULL                 COMMENT '基本单位ID',
    batch_flag          TINYINT       NOT NULL DEFAULT 0       COMMENT '批次管理 1是 0否',
    serial_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '序列号管理 1是 0否',
    expiry_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '效期管理 1是 0否',
    quality_grade       VARCHAR(32)   NULL                     COMMENT '质量等级字典编码，中文名称由租户数据字典维护',
    temp_zone           VARCHAR(32)   NULL                     COMMENT '温度要求：NORMAL=常温，CHILLED=冷藏，FROZEN=冷冻',
    default_warehouse_id BIGINT       NULL                     COMMENT '默认仓库ID',
    default_supplier_id BIGINT        NULL                     COMMENT '默认供应商ID',
    purchase_enabled    TINYINT       NOT NULL DEFAULT 1       COMMENT '可采购 1是 0否',
    sales_enabled       TINYINT       NOT NULL DEFAULT 1       COMMENT '可销售 1是 0否',
    version             INT           NOT NULL DEFAULT 0       COMMENT '数据版本，用于并发控制和WMS同步顺序判断',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    remark              VARCHAR(1000) NULL                     COMMENT '备注',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_goods_code (tenant_id, goods_code, delete_time),
    KEY idx_erp_goods_category (tenant_id, category_id, status),
    KEY idx_erp_goods_spu (tenant_id, spu_code),
    KEY idx_erp_goods_sync (tenant_id, version, update_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP商品/SKU主数据';

-- 9. 计量单位
CREATE TABLE IF NOT EXISTS t_erp_uom (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    uom_code            VARCHAR(32)   NOT NULL                 COMMENT '单位编码',
    uom_name            VARCHAR(64)   NOT NULL                 COMMENT '单位名称',
    precision_scale     TINYINT       NOT NULL DEFAULT 0       COMMENT '数量小数位 0-6',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    version             INT           NOT NULL DEFAULT 0       COMMENT '数据版本，用于并发控制和WMS同步顺序判断',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_uom_code (tenant_id, uom_code, delete_time),
    KEY idx_erp_uom_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP计量单位';

-- 10. 商品单位、包装与条码
CREATE TABLE IF NOT EXISTS t_erp_goods_uom (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    goods_id            BIGINT        NOT NULL                 COMMENT '商品ID',
    uom_id              BIGINT        NOT NULL                 COMMENT '单位ID',
    barcode             VARCHAR(128)  NULL                     COMMENT '包装条码',
    conversion_factor   DECIMAL(20,6) NOT NULL                 COMMENT '1个当前单位换算为多少基本单位，必须大于0',
    package_level       VARCHAR(32)   NOT NULL DEFAULT 'BASE'  COMMENT '包装层级：BASE=基本单位，INNER=内包装，CASE=箱，PALLET=托，CUSTOM=其他',
    package_length_value DECIMAL(18,4) NULL                    COMMENT '一个当前包装单位的长度数值',
    package_width_value DECIMAL(18,4) NULL                     COMMENT '一个当前包装单位的宽度数值',
    package_height_value DECIMAL(18,4) NULL                    COMMENT '一个当前包装单位的高度数值',
    dimension_unit      VARCHAR(16)   NULL                     COMMENT '尺寸单位：MM=毫米，CM=厘米，M=米',
    package_weight_value DECIMAL(18,4) NULL                    COMMENT '一个当前包装单位的重量数值',
    weight_unit         VARCHAR(16)   NULL                     COMMENT '重量单位：G=克，KG=千克，TON=吨',
    package_volume_value DECIMAL(18,4) NULL                    COMMENT '一个当前包装单位的体积数值',
    volume_unit         VARCHAR(16)   NULL                     COMMENT '体积单位：CM3=立方厘米，L=升，M3=立方米',
    version             INT           NOT NULL DEFAULT 0       COMMENT '数据版本，用于并发控制和WMS同步顺序判断',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_goods_uom (goods_id, uom_id, delete_time),
    UNIQUE KEY uk_erp_goods_barcode (tenant_id, barcode, delete_time),
    KEY idx_erp_goods_uom_sync (tenant_id, goods_id, version)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP商品单位、包装和条码';

-- 11. 商品分类
CREATE TABLE IF NOT EXISTS t_erp_goods_category (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    parent_id           BIGINT        NOT NULL DEFAULT 0       COMMENT '上级分类ID，0为根',
    category_code       VARCHAR(64)   NOT NULL                 COMMENT '分类编码',
    category_name       VARCHAR(128)  NOT NULL                 COMMENT '分类名称',
    sort_no             INT           NOT NULL DEFAULT 0       COMMENT '排序号',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_goods_category_code (tenant_id, category_code, delete_time),
    KEY idx_erp_goods_category_parent (tenant_id, parent_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP商品分类树';

-- 12. 客户
CREATE TABLE IF NOT EXISTS t_erp_customer (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    customer_code       VARCHAR(64)   NOT NULL                 COMMENT '客户编码',
    customer_name       VARCHAR(256)  NOT NULL                 COMMENT '客户名称',
    tax_no              VARCHAR(64)   NULL                     COMMENT '统一社会信用代码/税号',
    customer_category   VARCHAR(64)   NULL                     COMMENT '客户分类字典编码，中文名称由租户数据字典维护',
    sales_region        VARCHAR(64)   NULL                     COMMENT '销售区域字典编码，中文名称由租户数据字典维护',
    settlement_type     VARCHAR(32)   NULL                     COMMENT '结算方式字典编码：CASH=现结，MONTHLY=月结，PREPAID=预付，COD=货到付款',
    credit_status       VARCHAR(32)   NOT NULL DEFAULT 'NORMAL' COMMENT '信用状态：NORMAL=正常，FROZEN=冻结',
    dept_id             BIGINT        NOT NULL                 COMMENT '客户当前归属部门ID，用于部门范围、业务归属和统计',
    version             INT           NOT NULL DEFAULT 0       COMMENT '数据版本，用于并发控制',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    remark              VARCHAR(1000) NULL                     COMMENT '备注',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_customer_code (tenant_id, customer_code, delete_time),
    UNIQUE KEY uk_erp_customer_tax (tenant_id, tax_no, delete_time),
    KEY idx_erp_customer_dept (tenant_id, dept_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP客户主档';

-- 13. 客户负责人
CREATE TABLE IF NOT EXISTS t_erp_customer_owner (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    customer_id         BIGINT        NOT NULL                 COMMENT '客户ID',
    user_id             BIGINT        NOT NULL                 COMMENT '用户中心用户ID',
    is_primary          TINYINT       NOT NULL DEFAULT 0       COMMENT '是否主要负责人 1=主要负责人 0=协同负责人',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1=当前有效 0=已取消',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_customer_owner (tenant_id, customer_id, user_id, delete_time),
    KEY idx_erp_customer_owner_user (tenant_id, user_id, status, customer_id, is_primary),
    KEY idx_erp_customer_owner_customer (tenant_id, customer_id, status, is_primary)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP客户负责人';

-- 14. 客户地址
CREATE TABLE IF NOT EXISTS t_erp_customer_address (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    customer_id         BIGINT        NOT NULL                 COMMENT '客户ID',
    address_type        VARCHAR(32)   NOT NULL                 COMMENT '地址类型：SHIPPING=收货地址，INVOICING=开票地址，RETURN=退货地址',
    address_name        VARCHAR(128)  NULL                     COMMENT '地址名称',
    contact_name        VARCHAR(64)   NULL                     COMMENT '联系人',
    contact_phone       VARCHAR(32)   NULL                     COMMENT '联系电话',
    province            VARCHAR(64)   NULL                     COMMENT '省',
    city                VARCHAR(64)   NULL                     COMMENT '市',
    district            VARCHAR(64)   NULL                     COMMENT '区县',
    detail_address      VARCHAR(512)  NOT NULL                 COMMENT '详细地址',
    is_default          TINYINT       NOT NULL DEFAULT 0       COMMENT '是否默认 1是 0否',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_erp_customer_address (tenant_id, customer_id, address_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP客户地址';

-- 15. 供应商
CREATE TABLE IF NOT EXISTS t_erp_supplier (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    supplier_code       VARCHAR(64)   NOT NULL                 COMMENT '供应商编码',
    supplier_name       VARCHAR(256)  NOT NULL                 COMMENT '供应商名称',
    tax_no              VARCHAR(64)   NULL                     COMMENT '统一社会信用代码/税号',
    supplier_category   VARCHAR(64)   NULL                     COMMENT '供应商分类字典编码，中文名称由租户数据字典维护',
    settlement_type     VARCHAR(32)   NULL                     COMMENT '结算方式字典编码：CASH=现结，MONTHLY=月结，PREPAID=预付，COD=货到付款',
    settlement_days     INT           NULL                     COMMENT '账期天数',
    dept_id             BIGINT        NOT NULL                 COMMENT '数据归属部门快照，用于SELF/DEPT/DEPT_AND_CHILD/ALL_TENANT数据范围判断',
    version             INT           NOT NULL DEFAULT 0       COMMENT '数据版本，用于并发控制',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    remark              VARCHAR(1000) NULL                     COMMENT '备注',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_supplier_code (tenant_id, supplier_code, delete_time),
    UNIQUE KEY uk_erp_supplier_tax (tenant_id, tax_no, delete_time),
    KEY idx_erp_supplier_dept (tenant_id, dept_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP供应商主档';

-- 16. 供应商地址
CREATE TABLE IF NOT EXISTS t_erp_supplier_address (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    supplier_id         BIGINT        NOT NULL                 COMMENT '供应商ID',
    address_type        VARCHAR(32)   NOT NULL                 COMMENT '地址类型：PURCHASE=采购地址，RETURN=退货地址',
    address_name        VARCHAR(128)  NULL                     COMMENT '地址名称',
    contact_name        VARCHAR(64)   NULL                     COMMENT '联系人',
    contact_phone       VARCHAR(32)   NULL                     COMMENT '联系电话',
    province            VARCHAR(64)   NULL                     COMMENT '省',
    city                VARCHAR(64)   NULL                     COMMENT '市',
    district            VARCHAR(64)   NULL                     COMMENT '区县',
    detail_address      VARCHAR(512)  NOT NULL                 COMMENT '详细地址',
    is_default          TINYINT       NOT NULL DEFAULT 0       COMMENT '是否默认 1是 0否',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_erp_supplier_address (tenant_id, supplier_id, address_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP供应商地址';

-- 17. 仓库
CREATE TABLE IF NOT EXISTS t_erp_warehouse (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    warehouse_code      VARCHAR(64)   NOT NULL                 COMMENT '仓库编码',
    warehouse_name      VARCHAR(128)  NOT NULL                 COMMENT '仓库名称',
    province            VARCHAR(64)   NULL                     COMMENT '省',
    city                VARCHAR(64)   NULL                     COMMENT '市',
    district            VARCHAR(64)   NULL                     COMMENT '区县',
    detail_address      VARCHAR(512)  NULL                     COMMENT '详细地址',
    contact_name        VARCHAR(64)   NULL                     COMMENT '联系人',
    contact_phone       VARCHAR(32)   NULL                     COMMENT '联系电话',
    version             INT           NOT NULL DEFAULT 0       COMMENT '数据版本，用于并发控制和WMS同步顺序判断',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    remark              VARCHAR(1000) NULL                     COMMENT '备注',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_warehouse_code (tenant_id, warehouse_code, delete_time),
    KEY idx_erp_warehouse_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP仓库主数据';

-- 18. 税率配置
CREATE TABLE IF NOT EXISTS t_erp_tax_rate (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    tax_rate_code       VARCHAR(32)   NOT NULL                 COMMENT '税率编码',
    tax_rate_name       VARCHAR(64)   NOT NULL                 COMMENT '税率名称',
    tax_rate            DECIMAL(9,6)  NOT NULL                 COMMENT '税率比例，例如0.130000表示13%',
    status              TINYINT       NOT NULL DEFAULT 1       COMMENT '状态 1启用 0停用',
    version             INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_erp_tax_rate_code (tenant_id, tax_rate_code, delete_time),
    KEY idx_erp_tax_rate_status (tenant_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP税率配置';

-- 19. 价格与税率规则
CREATE TABLE IF NOT EXISTS t_erp_price_rule (
    id                  BIGINT        NOT NULL                 COMMENT '主键（雪花ID）',
    price_type          VARCHAR(16)   NOT NULL                 COMMENT '价格类型：PURCHASE=采购价，SALES=销售价',
    partner_type        VARCHAR(16)   NOT NULL                 COMMENT '价格对象类型：CUSTOMER=客户，SUPPLIER=供应商，ALL=全部',
    partner_id          BIGINT        NOT NULL DEFAULT 0       COMMENT '客户或供应商ID；ALL使用0',
    goods_uom_id        BIGINT        NOT NULL                 COMMENT '商品包装单位ID，关联t_erp_goods_uom.id',
    quantity_min        DECIMAL(20,6) NOT NULL DEFAULT 0       COMMENT '按该商品包装单位计算的最小适用数量',
    currency_code       VARCHAR(8)    NOT NULL DEFAULT 'CNY'   COMMENT '币种：CNY=人民币，USD=美元，EUR=欧元，HKD=港币',
    tax_included        TINYINT       NOT NULL DEFAULT 0       COMMENT '价格是否含税 1是 0否',
    tax_rate_id         BIGINT        NOT NULL                 COMMENT '税率配置ID，关联t_erp_tax_rate.id',
    tax_rate            DECIMAL(9,6)  NOT NULL                 COMMENT '税率比例快照，例如0.130000表示13%',
    unit_price          DECIMAL(20,6) NOT NULL                 COMMENT '每一商品包装单位的价格',
    valid_from          DATETIME(3)   NOT NULL                 COMMENT '生效时间',
    valid_to            DATETIME(3)   NULL                     COMMENT '失效时间；为空表示暂不设置失效时间',
    status              TINYINT       NOT NULL DEFAULT 0       COMMENT '状态 1启用 0停用；审批通过后由业务显式启用',
    version             INT           NOT NULL DEFAULT 0       COMMENT '乐观锁版本',
    tenant_id           VARCHAR(12)   NOT NULL                 COMMENT '租户ID',
    create_uid          BIGINT        NULL                     COMMENT '创建人ID',
    create_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    update_uid          BIGINT        NULL                     COMMENT '更新人ID',
    update_time         DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0       COMMENT '删除标记 0有效 1删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '删除时间哨兵值',
    delete_uid          BIGINT        NULL                     COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_erp_price_rule_scope (
        tenant_id, price_type, partner_type, partner_id, goods_uom_id, quantity_min, currency_code, valid_from, delete_time
    ),
    KEY idx_erp_price_rule_match (
        tenant_id, price_type, partner_type, partner_id, goods_uom_id, status, currency_code, valid_from, valid_to
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='ERP采购/销售价格与税率规则';
