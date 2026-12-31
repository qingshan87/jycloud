-- =============================================================================
-- JYCloud 企业 Agent 平台数据库初始化脚本
-- -----------------------------------------------------------------------------
-- 所属模块 : Agent 平台（建议 web/jy-agent）
-- 数据库   : MySQL 8.0+
-- 字符集   : utf8mb4 / utf8mb4_unicode_ci
-- 说明     : 仅创建 Agent 平台表，不建库、不执行 DROP、不写入业务种子数据。
--            脚本使用 CREATE TABLE IF NOT EXISTS，可重复执行。
-- -----------------------------------------------------------------------------
-- 设计约定：
--   1. 主键由应用侧雪花算法生成，不使用 AUTO_INCREMENT；
--   2. 可编辑实体使用 BaseEntity 审计字段和逻辑删除；
--   3. delete_time=1970-01-01 00:00:00.000 表示未删除；
--   4. 不使用数据库外键，跨表完整性由 Service 层校验；
--   5. Agent 版本发布后核心字段不可修改，修改必须生成新版本；
--   6. 模型接入配置不保存 last_test_status/last_test_time，
--      连接测试历史由 t_agent_model_test 独立保存；
--   7. API Key、工具原始敏感参数和完整模型响应不得明文落库或写日志；
--   8. 以下表需要加入 sys.tenant.tables：
--      t_agent_model_config, t_agent_model_test,
--      t_agent_definition, t_agent_version, t_agent_version_tool,
--      t_agent_access_grant, t_agent_session,
--      t_agent_project, t_agent_project_context, t_agent_run, t_agent_message,
--      t_agent_tool_call.
-- =============================================================================


-- =============================================================================
-- 1. 租户模型接入配置
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_model_config (
    id                  BIGINT        NOT NULL                  COMMENT '主键（雪花ID）',
    config_code         VARCHAR(64)   NOT NULL                  COMMENT '租户内稳定编码',
    config_name         VARCHAR(128)  NOT NULL                  COMMENT '模型接入配置名称',
    description         VARCHAR(512)  NULL                      COMMENT '配置说明',
    protocol            TINYINT       NOT NULL DEFAULT 1        COMMENT '接入协议 1=OpenAI兼容（当前唯一）',
    base_url            VARCHAR(512)  NOT NULL                  COMMENT '模型服务地址',
    credential_cipher   VARCHAR(8192) NOT NULL                  COMMENT '加密API Key',
    allowed_models      JSON          NOT NULL                  COMMENT '允许绑定的模型名称数组',
    status              TINYINT       NOT NULL DEFAULT 0        COMMENT '状态 0=草稿 1=已发布 2=已停用',
    credential_expires_at DATETIME    NULL                      COMMENT '凭证到期时间，NULL=未知/长期',
    tenant_id           VARCHAR(12)   NOT NULL                  COMMENT '租户ID',
    create_uid          BIGINT        NULL                      COMMENT '创建人ID',
    create_time         DATETIME      NULL                      COMMENT '创建时间',
    update_uid          BIGINT        NULL                      COMMENT '更新人ID',
    update_time         DATETIME      NULL                      COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0        COMMENT '删除标记 0=有效 1=删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                                COMMENT '删除时间；哨兵值表示未删除',
    delete_uid          BIGINT        NULL                      COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_agent_model_config_code (tenant_id, config_code, delete_time),
    KEY idx_agent_model_config_tenant_status (tenant_id, status, delete_flag)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent租户模型接入配置';


-- =============================================================================
-- 2. 模型连接测试记录
-- -----------------------------------------------------------------------------
-- 可选审计表。产品只需要即时测试结果时，可以不写入本表。
-- 不保存 API Key、完整请求和完整响应。
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_model_test (
    id                  BIGINT        NOT NULL                  COMMENT '主键（雪花ID）',
    model_config_id     BIGINT        NOT NULL                  COMMENT '模型接入配置ID',
    model_name          VARCHAR(128)  NULL                      COMMENT '测试使用的模型',
    result              TINYINT       NOT NULL                  COMMENT '测试结果 0=失败 1=成功',
    http_status         INT           NULL                      COMMENT '上游HTTP状态码',
    duration_ms         INT           NULL                      COMMENT '测试耗时（毫秒）',
    error_code          VARCHAR(64)   NULL                      COMMENT '脱敏错误码',
    error_message       VARCHAR(512)  NULL                      COMMENT '脱敏错误摘要',
    tenant_id           VARCHAR(12)   NOT NULL                  COMMENT '租户ID',
    create_uid          BIGINT        NOT NULL                  COMMENT '创建人ID',
    create_time         DATETIME      NOT NULL                  COMMENT '创建时间',
    PRIMARY KEY (id),
    KEY idx_agent_model_test_config_time (tenant_id, model_config_id, create_time),
    KEY idx_agent_model_test_user_time (tenant_id, create_uid, create_time)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent模型连接测试记录';


-- =============================================================================
-- 3. Agent 定义
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_definition (
    id                          BIGINT        NOT NULL              COMMENT '主键（雪花ID）',
    agent_code                  VARCHAR(64)   NOT NULL              COMMENT '租户内稳定编码',
    agent_name                  VARCHAR(128)  NOT NULL              COMMENT 'Agent名称',
    description                 VARCHAR(1024) NULL                  COMMENT 'Agent简介',
    icon                        VARCHAR(512)  NULL                  COMMENT '图标地址或标识',
    owner_user_id               BIGINT        NOT NULL              COMMENT '负责人用户ID',
    access_mode                 TINYINT       NOT NULL DEFAULT 1    COMMENT '使用范围 1=指定授权 2=租户内公开',
    status                      TINYINT       NOT NULL DEFAULT 0    COMMENT '状态 0=草稿 1=已发布 2=已停用',
    sort                        INT           NOT NULL DEFAULT 0    COMMENT '排序',
    tenant_id                   VARCHAR(12)   NOT NULL              COMMENT '租户ID',
    create_uid                  BIGINT        NULL                  COMMENT '创建人ID',
    create_time                 DATETIME      NULL                  COMMENT '创建时间',
    update_uid                  BIGINT        NULL                  COMMENT '更新人ID',
    update_time                 DATETIME      NULL                  COMMENT '更新时间',
    delete_flag                 TINYINT       NOT NULL DEFAULT 0    COMMENT '删除标记 0=有效 1=删除',
    delete_time                 DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                                    COMMENT '删除时间；哨兵值表示未删除',
    delete_uid                  BIGINT        NULL                  COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_agent_definition_code (tenant_id, agent_code, delete_time),
    KEY idx_agent_definition_tenant_status (tenant_id, status, delete_flag),
    KEY idx_agent_definition_owner (tenant_id, owner_user_id, delete_flag)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent定义';


-- =============================================================================
-- 4. Agent 版本
-- -----------------------------------------------------------------------------
-- 发布后核心配置不可迭代修改。模型接入配置 ID 只引用，不复制 API Key。
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_version (
    id                  BIGINT        NOT NULL                  COMMENT '主键（雪花ID）',
    agent_id            BIGINT        NOT NULL                  COMMENT 'Agent定义ID',
    version_no          INT           NOT NULL                  COMMENT 'Agent内版本号',
    status              TINYINT       NOT NULL DEFAULT 0        COMMENT '状态 0=草稿 1=当前发布 2=历史发布',
    agent_name_snapshot VARCHAR(128)  NOT NULL                  COMMENT 'Agent名称快照',
    description_snapshot VARCHAR(1024) NULL                     COMMENT 'Agent简介快照',
    icon_snapshot       VARCHAR(512)  NULL                      COMMENT '图标快照',
    model_config_id     BIGINT        NOT NULL                  COMMENT '租户模型接入配置ID',
    model_name          VARCHAR(128)  NOT NULL                  COMMENT '绑定模型名称',
    model_params        JSON          NOT NULL                  COMMENT '模型生成参数',
    system_prompt       LONGTEXT      NOT NULL                  COMMENT '系统提示词',
    welcome_message     VARCHAR(2048) NULL                      COMMENT '欢迎语',
    suggested_prompts   JSON          NULL                      COMMENT '推荐问题数组',
    runtime_config      JSON          NOT NULL                  COMMENT '最大步骤、超时等运行参数',
    config_hash         CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL
                                                                COMMENT '版本核心配置SHA-256',
    release_note        VARCHAR(2048) NULL                      COMMENT '发布说明',
    published_uid       BIGINT        NULL                      COMMENT '发布人ID',
    published_time      DATETIME      NULL                      COMMENT '发布时间',
    tenant_id           VARCHAR(12)   NOT NULL                  COMMENT '租户ID',
    create_uid          BIGINT        NULL                      COMMENT '创建人ID',
    create_time         DATETIME      NULL                      COMMENT '创建时间',
    update_uid          BIGINT        NULL                      COMMENT '更新人ID',
    update_time         DATETIME      NULL                      COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0        COMMENT '删除标记 0=有效 1=删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                                COMMENT '删除时间；哨兵值表示未删除',
    delete_uid          BIGINT        NULL                      COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_agent_version_no (agent_id, version_no, delete_time),
    KEY idx_agent_version_tenant_status (tenant_id, status, delete_flag),
    KEY idx_agent_version_agent_status (agent_id, status, delete_flag),
    KEY idx_agent_version_model_config (model_config_id, delete_flag)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent不可变版本快照';


-- =============================================================================
-- 5. Agent 版本工具绑定
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_version_tool (
    id              BIGINT        NOT NULL               COMMENT '主键（雪花ID）',
    agent_version_id BIGINT       NOT NULL               COMMENT 'Agent版本ID',
    tool_source     TINYINT       NOT NULL               COMMENT '工具来源 1=MCP 2=内置',
    tool_id         BIGINT        NULL                   COMMENT '工具目录ID，内置工具可为空',
    tool_code       VARCHAR(64)   NOT NULL               COMMENT '工具编码快照',
    tool_name       VARCHAR(128)  NULL                   COMMENT '工具名称快照',
    execution_mode  TINYINT       NOT NULL DEFAULT 2     COMMENT '执行方式 1=自动执行 2=执行前确认',
    tenant_id       VARCHAR(12)   NOT NULL               COMMENT '租户ID',
    create_uid      BIGINT        NULL                   COMMENT '创建人ID',
    create_time     DATETIME      NULL                   COMMENT '创建时间',
    update_uid      BIGINT        NULL                   COMMENT '更新人ID',
    update_time     DATETIME      NULL                   COMMENT '更新时间',
    delete_flag     TINYINT       NOT NULL DEFAULT 0     COMMENT '删除标记 0=有效 1=删除',
    delete_time     DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                          COMMENT '删除时间；哨兵值表示未删除',
    delete_uid      BIGINT        NULL                   COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_agent_version_tool (agent_version_id, tool_source, tool_code, delete_time),
    KEY idx_agent_version_tool_tenant (tenant_id, agent_version_id, delete_flag),
    KEY idx_agent_version_tool_source (tool_source, tool_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent版本工具绑定';


-- =============================================================================
-- 6. Agent 指定授权
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_access_grant (
    id              BIGINT        NOT NULL               COMMENT '主键（雪花ID）',
    agent_id        BIGINT        NOT NULL               COMMENT 'Agent定义ID',
    subject_type    TINYINT       NOT NULL               COMMENT '授权对象类型 1=用户 2=角色 3=部门',
    subject_id      BIGINT        NOT NULL               COMMENT '授权对象ID',
    tenant_id       VARCHAR(12)   NOT NULL               COMMENT '租户ID',
    create_uid      BIGINT        NULL                   COMMENT '创建人ID',
    create_time     DATETIME      NULL                   COMMENT '创建时间',
    update_uid      BIGINT        NULL                   COMMENT '更新人ID',
    update_time     DATETIME      NULL                   COMMENT '更新时间',
    delete_flag     TINYINT       NOT NULL DEFAULT 0     COMMENT '删除标记 0=有效 1=删除',
    delete_time     DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                          COMMENT '删除时间；哨兵值表示未删除',
    delete_uid      BIGINT        NULL                   COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_agent_access_grant (
        agent_id, subject_type, subject_id, delete_time
    ),
    KEY idx_agent_access_subject (
        tenant_id, subject_type, subject_id, delete_flag
    ),
    KEY idx_agent_access_agent (tenant_id, agent_id, delete_flag)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent指定授权';


-- =============================================================================
-- 7. 个人项目
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_project (
    id              BIGINT        NOT NULL               COMMENT '主键（雪花ID）',
    user_id         BIGINT        NOT NULL               COMMENT '所属用户ID',
    project_name    VARCHAR(128)  NOT NULL               COMMENT '项目名称',
    description     VARCHAR(1024) NULL                   COMMENT '项目说明',
    status          TINYINT       NOT NULL DEFAULT 1     COMMENT '状态 0=停用 1=启用',
    tenant_id       VARCHAR(12)   NOT NULL               COMMENT '租户ID',
    create_uid      BIGINT        NULL                   COMMENT '创建人ID',
    create_time     DATETIME      NULL                   COMMENT '创建时间',
    update_uid      BIGINT        NULL                   COMMENT '更新人ID',
    update_time     DATETIME      NULL                   COMMENT '更新时间',
    delete_flag     TINYINT       NOT NULL DEFAULT 0     COMMENT '删除标记 0=有效 1=删除',
    delete_time     DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                          COMMENT '删除时间；哨兵值表示未删除',
    delete_uid      BIGINT        NULL                   COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_agent_project_user (
        tenant_id, user_id, status, delete_flag
    )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent个人项目';


-- =============================================================================
-- 8. 个人项目上下文
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_project_context (
    id                  BIGINT        NOT NULL               COMMENT '主键（雪花ID）',
    user_id             BIGINT        NOT NULL               COMMENT '所属用户ID',
    project_id          BIGINT        NOT NULL               COMMENT '项目ID',
    context_type        TINYINT       NOT NULL               COMMENT '上下文类型 1=事实 2=偏好 3=任务摘要 4=产物 5=引用',
    title               VARCHAR(255)  NULL                   COMMENT '上下文标题',
    content             LONGTEXT      NOT NULL               COMMENT '上下文内容',
    content_hash        CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL
                                                             COMMENT '内容SHA-256',
    source_agent_id     BIGINT        NULL                   COMMENT '来源AgentID',
    source_session_id   BIGINT        NULL                   COMMENT '来源会话ID',
    source_message_id   BIGINT        NULL                   COMMENT '来源消息ID',
    expires_at          DATETIME      NULL                   COMMENT '过期时间',
    status              TINYINT       NOT NULL DEFAULT 1     COMMENT '状态 0=停用 1=有效 2=待确认',
    tenant_id           VARCHAR(12)   NOT NULL               COMMENT '租户ID',
    create_uid          BIGINT        NULL                   COMMENT '创建人ID',
    create_time         DATETIME      NULL                   COMMENT '创建时间',
    update_uid          BIGINT        NULL                   COMMENT '更新人ID',
    update_time         DATETIME      NULL                   COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0     COMMENT '删除标记 0=有效 1=删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                            COMMENT '删除时间；哨兵值表示未删除',
    delete_uid          BIGINT        NULL                   COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_agent_project_context (
        tenant_id, user_id, project_id, status, delete_flag
    ),
    KEY idx_agent_project_context_source (
        source_session_id, source_message_id
    )
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent个人项目上下文';


-- =============================================================================
-- 9. Agent 会话
-- -----------------------------------------------------------------------------
-- 会话主键 id 同时作为 AgentScope sessionId。
-- AgentScope userId 使用 tenantId:userId，避免跨租户状态碰撞。
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_session (
    id                  BIGINT        NOT NULL               COMMENT '主键（雪花ID）',
    user_id             BIGINT        NOT NULL               COMMENT '用户ID',
    agent_id            BIGINT        NOT NULL               COMMENT 'Agent定义ID',
    agent_version_id    BIGINT        NOT NULL               COMMENT '固化Agent版本ID',
    project_id          BIGINT        NULL                   COMMENT '项目ID；为空表示普通会话，非空表示项目会话',
    title               VARCHAR(255)  NULL                   COMMENT '会话标题',
    status              TINYINT       NOT NULL DEFAULT 0     COMMENT '状态 0=进行中 1=已结束 2=已归档',
    last_message_at     DATETIME      NULL                   COMMENT '最近消息时间',
    closed_at           DATETIME      NULL                   COMMENT '结束时间',
    tenant_id           VARCHAR(12)   NOT NULL               COMMENT '租户ID',
    create_uid          BIGINT        NULL                   COMMENT '创建人ID',
    create_time         DATETIME      NULL                   COMMENT '创建时间',
    update_uid          BIGINT        NULL                   COMMENT '更新人ID',
    update_time         DATETIME      NULL                   COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0     COMMENT '删除标记 0=有效 1=删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                            COMMENT '删除时间；哨兵值表示未删除',
    delete_uid          BIGINT        NULL                   COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_agent_session_user (
        tenant_id, user_id, status, last_message_at, delete_flag
    ),
    KEY idx_agent_session_agent_version (
        agent_id, agent_version_id, delete_flag
    ),
    KEY idx_agent_session_project (project_id, user_id, delete_flag)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent会话';


-- =============================================================================
-- 10. Agent 运行
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_run (
    id                  BIGINT        NOT NULL               COMMENT '主键（雪花ID）',
    user_id             BIGINT        NOT NULL               COMMENT '用户ID',
    session_id          BIGINT        NOT NULL               COMMENT '会话ID',
    request_id          VARCHAR(64)   NULL                   COMMENT '请求链路ID',
    agent_reply_id      VARCHAR(64)   NULL                   COMMENT 'AgentScope回复ID',
    agent_id            BIGINT        NOT NULL               COMMENT 'Agent定义ID',
    agent_version_id    BIGINT        NOT NULL               COMMENT 'Agent版本ID',
    model_config_id     BIGINT        NOT NULL               COMMENT '模型接入配置ID',
    model_name          VARCHAR(128)  NOT NULL               COMMENT '模型名称快照',
    status              TINYINT       NOT NULL DEFAULT 0     COMMENT '运行状态 0=运行中 1=成功 2=失败 3=取消 4=中断',
    generate_reason     VARCHAR(32)   NULL                   COMMENT 'Agent生成原因',
    input_tokens        INT           NULL                   COMMENT '输入Token',
    output_tokens       INT           NULL                   COMMENT '输出Token',
    duration_ms         INT           NULL                   COMMENT '运行耗时',
    error_code          VARCHAR(64)   NULL                   COMMENT '脱敏错误码',
    error_message       VARCHAR(512)  NULL                   COMMENT '脱敏错误摘要',
    started_at          DATETIME      NOT NULL               COMMENT '开始时间',
    finished_at         DATETIME      NULL                   COMMENT '结束时间',
    tenant_id           VARCHAR(12)   NOT NULL               COMMENT '租户ID',
    create_uid          BIGINT        NULL                   COMMENT '创建人ID',
    create_time         DATETIME      NULL                   COMMENT '创建时间',
    update_uid          BIGINT        NULL                   COMMENT '更新人ID',
    update_time         DATETIME      NULL                   COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0     COMMENT '删除标记 0=有效 1=删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                            COMMENT '删除时间；哨兵值表示未删除',
    delete_uid          BIGINT        NULL                   COMMENT '删除人ID',
    PRIMARY KEY (id),
    KEY idx_agent_run_session (session_id, started_at),
    KEY idx_agent_run_user (tenant_id, user_id, started_at),
    KEY idx_agent_run_request (request_id),
    KEY idx_agent_run_version (agent_version_id, delete_flag)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent运行记录';


-- =============================================================================
-- 11. Agent 消息
-- -----------------------------------------------------------------------------
-- 只保存最终落库消息，不保存每个SSE增量事件。
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_message (
    id              BIGINT        NOT NULL               COMMENT '主键（雪花ID）',
    user_id         BIGINT        NOT NULL               COMMENT '用户ID',
    session_id      BIGINT        NOT NULL               COMMENT '会话ID',
    run_id          BIGINT        NOT NULL               COMMENT '运行ID',
    agent_reply_id  VARCHAR(64)   NULL                   COMMENT 'AgentScope回复ID',
    sequence_no     INT           NOT NULL               COMMENT '会话内顺序号',
    message_role    TINYINT       NOT NULL               COMMENT '消息角色 1=用户 2=助手',
    content_format  TINYINT       NOT NULL DEFAULT 1     COMMENT '内容格式 1=文本 2=Markdown 3=JSON',
    content         MEDIUMTEXT    NOT NULL               COMMENT '最终消息内容',
    tenant_id       VARCHAR(12)   NOT NULL               COMMENT '租户ID',
    create_uid      BIGINT        NULL                   COMMENT '创建人ID',
    create_time     DATETIME      NULL                   COMMENT '创建时间',
    update_uid      BIGINT        NULL                   COMMENT '更新人ID',
    update_time     DATETIME      NULL                   COMMENT '更新时间',
    delete_flag     TINYINT       NOT NULL DEFAULT 0     COMMENT '删除标记 0=有效 1=删除',
    delete_time     DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                          COMMENT '删除时间；哨兵值表示未删除',
    delete_uid      BIGINT        NULL                   COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_agent_message_sequence (session_id, sequence_no, delete_time),
    KEY idx_agent_message_run (run_id, sequence_no),
    KEY idx_agent_message_session (tenant_id, user_id, session_id, delete_flag)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent会话最终消息';


-- =============================================================================
-- 12. Agent 工具调用与人工确认
-- -----------------------------------------------------------------------------
-- 原始参数如需用于确认后恢复，必须加密保存；普通查询只读取脱敏摘要。
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_agent_tool_call (
    id                  BIGINT        NOT NULL               COMMENT '主键（雪花ID）',
    user_id             BIGINT        NOT NULL               COMMENT '用户ID',
    session_id          BIGINT        NOT NULL               COMMENT '会话ID',
    run_id              BIGINT        NOT NULL               COMMENT '运行ID',
    agent_tool_call_id  VARCHAR(128)  NOT NULL               COMMENT 'AgentScope toolCallId',
    tool_source         TINYINT       NOT NULL               COMMENT '工具来源 1=MCP 2=内置',
    tool_id             BIGINT        NULL                   COMMENT '工具目录ID',
    tool_code           VARCHAR(64)   NOT NULL               COMMENT '工具编码快照',
    tool_name           VARCHAR(128)  NULL                   COMMENT '工具名称快照',
    permission_decision TINYINT       NOT NULL DEFAULT 2     COMMENT '权限决策 1=ALLOW（允许） 2=ASK（需确认） 3=DENY（拒绝）',
    status              TINYINT       NOT NULL DEFAULT 0     COMMENT '工具调用状态 0=等待 1=待确认 2=执行中 3=成功 4=拒绝 5=失败 6=取消 7=确认过期',
    args_summary        JSON          NULL                   COMMENT '脱敏参数摘要',
    args_cipher         MEDIUMTEXT    NULL                   COMMENT '确认恢复所需的加密原始参数',
    args_hash           CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL
                                                            COMMENT '参数SHA-256',
    result_summary      VARCHAR(2048) NULL                   COMMENT '脱敏结果摘要',
    approval_requested_at DATETIME   NULL                   COMMENT '请求确认时间',
    approval_expires_at DATETIME     NULL                   COMMENT '确认过期时间',
    approved_by         BIGINT        NULL                   COMMENT '确认人ID',
    approved_at         DATETIME      NULL                   COMMENT '确认时间',
    approval_comment    VARCHAR(512)  NULL                   COMMENT '确认备注',
    error_code          VARCHAR(64)   NULL                   COMMENT '脱敏错误码',
    error_message       VARCHAR(512)  NULL                   COMMENT '脱敏错误摘要',
    started_at          DATETIME      NULL                   COMMENT '开始时间',
    finished_at         DATETIME      NULL                   COMMENT '结束时间',
    duration_ms         INT           NULL                   COMMENT '执行耗时',
    tenant_id           VARCHAR(12)   NOT NULL               COMMENT '租户ID',
    create_uid          BIGINT        NULL                   COMMENT '创建人ID',
    create_time         DATETIME      NULL                   COMMENT '创建时间',
    update_uid          BIGINT        NULL                   COMMENT '更新人ID',
    update_time         DATETIME      NULL                   COMMENT '更新时间',
    delete_flag         TINYINT       NOT NULL DEFAULT 0     COMMENT '删除标记 0=有效 1=删除',
    delete_time         DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                            COMMENT '删除时间；哨兵值表示未删除',
    delete_uid          BIGINT        NULL                   COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_agent_tool_call (
        run_id, agent_tool_call_id, delete_time
    ),
    KEY idx_agent_tool_call_session (
        tenant_id, user_id, session_id, started_at
    ),
    KEY idx_agent_tool_call_status (run_id, status),
    KEY idx_agent_tool_call_approval (status, approval_expires_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'Agent工具调用与人工确认';


-- =============================================================================
-- 13. 旧上下文模式设计清理
-- -----------------------------------------------------------------------------
-- 会话归属仅由 t_agent_session.project_id 决定，不再保存 context_mode。
-- Agent 版本不再保存 context_policy。以下语句可重复执行。
-- =============================================================================
SET @drop_agent_context_policy = (
    SELECT IF(COUNT(*) > 0,
              'ALTER TABLE t_agent_version DROP COLUMN context_policy',
              'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 't_agent_version'
      AND COLUMN_NAME = 'context_policy'
);
PREPARE drop_agent_context_policy_stmt FROM @drop_agent_context_policy;
EXECUTE drop_agent_context_policy_stmt;
DEALLOCATE PREPARE drop_agent_context_policy_stmt;

SET @drop_agent_session_context_mode = (
    SELECT IF(COUNT(*) > 0,
              'ALTER TABLE t_agent_session DROP COLUMN context_mode',
              'SELECT 1')
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 't_agent_session'
      AND COLUMN_NAME = 'context_mode'
);
PREPARE drop_agent_session_context_mode_stmt FROM @drop_agent_session_context_mode;
EXECUTE drop_agent_session_context_mode_stmt;
DEALLOCATE PREPARE drop_agent_session_context_mode_stmt;


-- =============================================================================
-- 14. 运营概览查询索引
-- -----------------------------------------------------------------------------
-- CREATE TABLE IF NOT EXISTS 不会给已有表补索引，以下语句可重复执行。
-- =============================================================================
SET @add_agent_run_operations_index = (
    SELECT IF(COUNT(*) = 0,
              'ALTER TABLE t_agent_run ADD INDEX idx_agent_run_operations (tenant_id, started_at, status, delete_flag)',
              'SELECT 1')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 't_agent_run'
      AND INDEX_NAME = 'idx_agent_run_operations'
);
PREPARE add_agent_run_operations_stmt FROM @add_agent_run_operations_index;
EXECUTE add_agent_run_operations_stmt;
DEALLOCATE PREPARE add_agent_run_operations_stmt;

SET @add_agent_run_agent_operations_index = (
    SELECT IF(COUNT(*) = 0,
              'ALTER TABLE t_agent_run ADD INDEX idx_agent_run_agent_operations (tenant_id, agent_id, started_at, status, delete_flag)',
              'SELECT 1')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 't_agent_run'
      AND INDEX_NAME = 'idx_agent_run_agent_operations'
);
PREPARE add_agent_run_agent_operations_stmt
    FROM @add_agent_run_agent_operations_index;
EXECUTE add_agent_run_agent_operations_stmt;
DEALLOCATE PREPARE add_agent_run_agent_operations_stmt;

SET @add_agent_tool_operations_index = (
    SELECT IF(COUNT(*) = 0,
              'ALTER TABLE t_agent_tool_call ADD INDEX idx_agent_tool_call_operations (tenant_id, tool_source, tool_code, status, delete_flag)',
              'SELECT 1')
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 't_agent_tool_call'
      AND INDEX_NAME = 'idx_agent_tool_call_operations'
);
PREPARE add_agent_tool_operations_stmt FROM @add_agent_tool_operations_index;
EXECUTE add_agent_tool_operations_stmt;
DEALLOCATE PREPARE add_agent_tool_operations_stmt;


-- =============================================================================
-- 15. 建表后自检
-- =============================================================================
-- SHOW CREATE TABLE t_agent_model_config;
-- SHOW CREATE TABLE t_agent_model_test;
-- SHOW CREATE TABLE t_agent_definition;
-- SHOW CREATE TABLE t_agent_version;
-- SHOW CREATE TABLE t_agent_version_tool;
-- SHOW CREATE TABLE t_agent_access_grant;
-- SHOW CREATE TABLE t_agent_project;
-- SHOW CREATE TABLE t_agent_project_context;
-- SHOW CREATE TABLE t_agent_session;
-- SHOW CREATE TABLE t_agent_run;
-- SHOW CREATE TABLE t_agent_message;
-- SHOW CREATE TABLE t_agent_tool_call;
