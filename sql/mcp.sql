-- =============================================================================
-- JYCloud MCP 服务数据库初始化脚本
-- -----------------------------------------------------------------------------
-- 所属模块 : web/jy-mcp
-- 数据库   : MySQL 8.0+
-- 字符集   : utf8mb4 / utf8mb4_unicode_ci
-- 说明     : 仅创建 MCP 表，不建库、不执行 DROP、不写入业务种子数据，可重复执行。
-- 迁移提示 : CREATE TABLE IF NOT EXISTS 不会为已存在的旧表补列；
--            若环境中已有参考项目建出的 MCP 表，必须先做字段对比和迁移，不能直接依赖本脚本。
--
-- 设计约定：
--   1. 主键由应用侧雪花算法生成，所有表均不使用 AUTO_INCREMENT；
--   2. 公共审计字段与 BaseEntity 对齐，继承 BaseEntity 的表必须包含
--      create_uid/create_time/update_uid/update_time/delete_flag/delete_time/delete_uid；
--   3. 逻辑删除仍以 delete_flag 为准。需要支持“删除后重建同名数据”的表，
--      使用 delete_time 哨兵值与业务唯一键组成联合唯一索引；
--      删除时必须由同一条 UPDATE 写入 delete_flag=1 和真实的 delete_time；
--   4. t_mcp_tool 为平台级工具目录，不参与租户隔离；
--      t_mcp_role_tool 为租户级数据，需要登记到 sys.tenant.tables；
--      t_mcp_user_api_key 为租户级数据，但因 API Key 校验发生在无租户上下文内部调用中，
--      需要登记到 sys.tenant.ignore-tables，由 Service 层对控制面操作显式校验 tenant_id；
--      t_mcp_call_log 暂不参与租户插件，查询层必须按操作者权限显式过滤 tenant_id；
--   5. 不使用数据库外键，关联完整性由业务服务保证，避免微服务表结构强耦合；
--   6. t_mcp_user_api_key.key_cipher 与参考 MCP 服务保持一致：
--      保存 AES-256-GCM 密文，仅“查看密钥”接口按权限解密；
--      密钥明文、密文均不得进入 Redis 缓存或日志。
--   7. 不设置 MCP 独立权限组，也不设置全量工具授权；
--      用户角色复用 t_user_authority -> t_role，角色可调用的工具由
--      t_mcp_role_tool 显式绑定，未绑定即拒绝。
--   8. 租户最大可用工具集与现有“租户全量菜单”逻辑一致：
--      取当前 tenant_id 下启用的内置管理员角色（tenant_admin；默认租户还包含 super_admin）
--      在 t_mcp_role_tool 中显式绑定的启用工具。普通角色绑定的工具必须属于该集合；
--      用户最终可用工具 = 租户最大工具集 ∩ 用户所有启用角色绑定工具 ∩ 当前启用工具。
-- =============================================================================


-- =============================================================================
-- 1. MCP 工具注册表（平台级）
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_mcp_tool (
    id              BIGINT        NOT NULL               COMMENT '主键（雪花ID）',
    tool_code       VARCHAR(64)   NOT NULL               COMMENT '工具名，snake_case，平台内活跃数据唯一',
    tool_name       VARCHAR(128)  NOT NULL               COMMENT '工具展示名',
    description     VARCHAR(1024) NOT NULL               COMMENT '供 LLM 理解的工具描述',
    client_id       VARCHAR(12)   NOT NULL               COMMENT '所属业务系统ID（引用 t_client.client_id，不建外键）',
    target_type     TINYINT       NOT NULL DEFAULT 1     COMMENT '上游类型 1=内部服务 2=外部API',
    target_service  VARCHAR(128)  NULL                   COMMENT '内部服务在 Nacos 中的服务名，target_type=1 时使用',
    base_url        VARCHAR(512)  NULL                   COMMENT '外部API基地址，target_type=2 时使用',
    http_method     VARCHAR(8)    NOT NULL               COMMENT '上游请求方法 GET/POST/PUT/PATCH/DELETE',
    url_template    VARCHAR(512)  NOT NULL               COMMENT '上游URL路径模板，支持 {param} 占位符',
    content_type    VARCHAR(16)   NULL                   COMMENT '请求体类型 JSON/FORM；无请求体时可为空',
    auth_type       TINYINT       NOT NULL DEFAULT 1     COMMENT '上游鉴权 0=无 1=透传平台JWT 2=静态请求头',
    param_fields    JSON          NULL                   COMMENT 'MCP入参字段树，运行时编译为 inputSchema',
    upstream_config JSON          NULL                   COMMENT '上游静态请求头、固定查询参数、超时等配置',
    response_spec   JSON          NULL                   COMMENT '上游响应解析、字段说明、裁剪和脱敏规则',
    status          TINYINT       NOT NULL DEFAULT 1     COMMENT '状态 1=启用 0=停用',
    create_uid      BIGINT        NULL                   COMMENT '创建人ID',
    create_time     DATETIME      NULL                   COMMENT '创建时间',
    update_uid      BIGINT        NULL                   COMMENT '更新人ID',
    update_time     DATETIME      NULL                   COMMENT '更新时间',
    delete_flag     TINYINT       NOT NULL DEFAULT 0     COMMENT '删除标记 0=有效 1=删除',
    delete_time     DATETIME(3)   NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                          COMMENT '删除时间；1970-01-01 00:00:00.000=未删除',
    delete_uid      BIGINT        NULL                   COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_mcp_tool_code (tool_code, delete_time),
    KEY idx_mcp_tool_client (client_id),
    KEY idx_mcp_tool_status (status),
    KEY idx_mcp_tool_target_service (target_service),
    KEY idx_mcp_tool_target_type (target_type)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'MCP工具注册表（平台级）';


-- =============================================================================
-- 2. 角色与工具关联（租户级）
-- -----------------------------------------------------------------------------
-- 用户工具权限 = 当前租户下所有启用角色绑定工具的并集。
-- t_user_authority.category=0 负责用户与角色关联，本表不再保存用户或权限组。
-- 工具启用但未绑定到角色时默认不可调用，不提供隐式全量授权。
-- 租户最大可用工具集来自启用的 tenant_admin（默认租户还包含 super_admin）
-- 在本表中的绑定结果；普通角色只能从该集合中继续分配工具。
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_mcp_role_tool (
    id          BIGINT      NOT NULL               COMMENT '主键（雪花ID）',
    role_id     BIGINT      NOT NULL               COMMENT '角色ID（引用 t_role.role_id，不建外键）',
    tool_id     BIGINT      NOT NULL               COMMENT '工具ID（引用 t_mcp_tool.id，不建外键）',
    tenant_id   VARCHAR(12) NOT NULL               COMMENT '租户ID，必须与角色所属租户一致',
    create_uid  BIGINT      NULL                   COMMENT '创建人ID',
    create_time DATETIME    NULL                   COMMENT '创建时间',
    update_uid  BIGINT      NULL                   COMMENT '更新人ID',
    update_time DATETIME    NULL                   COMMENT '更新时间',
    delete_flag TINYINT     NOT NULL DEFAULT 0     COMMENT '删除标记 0=有效 1=删除',
    delete_time DATETIME(3) NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                     COMMENT '删除时间；1970-01-01 00:00:00.000=未删除',
    delete_uid  BIGINT      NULL                   COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_mcp_role_tool (role_id, tool_id, delete_time),
    KEY idx_mcp_role_tool_tenant (tenant_id, role_id, delete_flag),
    KEY idx_mcp_role_tool_tool (tool_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'MCP角色-工具关联（租户级）';


-- =============================================================================
-- 3. 用户 API Key（租户级）
-- -----------------------------------------------------------------------------
-- 密钥格式建议：jymk_<32位去连字符UUID>，共37字符。
-- key_hash 用于认证查询，key_cipher 仅用于有权限的管理员回显完整密钥。
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_mcp_user_api_key (
    id           BIGINT       NOT NULL              COMMENT '主键（雪花ID）',
    user_id      BIGINT       NOT NULL              COMMENT '用户ID（引用 t_user.user_id）',
    key_hash     CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL
                                                     COMMENT 'SHA-256(完整密钥)，认证查询键，不可逆',
    key_cipher   VARCHAR(255) NULL                  COMMENT 'AES-256-GCM密文，base64(IV|密文|tag)',
    key_name     VARCHAR(64)  NULL                  COMMENT '密钥备注',
    expires_at   DATETIME     NULL                  COMMENT '过期时间，NULL=长期有效',
    status       TINYINT      NOT NULL DEFAULT 1    COMMENT '状态 1=启用 0=停用 -1=已过期',
    last_used_at DATETIME     NULL                  COMMENT '最近使用时间',
    tenant_id    VARCHAR(12)  NOT NULL              COMMENT '所属租户ID',
    create_uid   BIGINT       NULL                  COMMENT '创建人ID',
    create_time  DATETIME     NULL                  COMMENT '创建时间',
    update_uid   BIGINT       NULL                  COMMENT '更新人ID',
    update_time  DATETIME     NULL                  COMMENT '更新时间',
    delete_flag  TINYINT      NOT NULL DEFAULT 0    COMMENT '删除标记 0=有效 1=删除',
    delete_time  DATETIME(3)  NOT NULL DEFAULT '1970-01-01 00:00:00.000'
                                                     COMMENT '删除时间；1970-01-01 00:00:00.000=未删除',
    delete_uid   BIGINT       NULL                  COMMENT '删除人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_mcp_api_key_hash (key_hash),
    KEY idx_mcp_api_key_tenant_user (tenant_id, user_id, delete_flag),
    KEY idx_mcp_api_key_status_expire (status, expires_at)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'MCP用户API Key（租户级）';


-- =============================================================================
-- 4. MCP 工具调用审计
-- -----------------------------------------------------------------------------
-- 纯追加表，不继承 BaseEntity，不参与逻辑删除。
-- user_name/tool_name 为调用时快照，避免用户或工具改名、删除后历史记录失真。
-- =============================================================================
CREATE TABLE IF NOT EXISTS t_mcp_call_log (
    id           BIGINT        NOT NULL              COMMENT '主键（雪花ID）',
    request_id   VARCHAR(64)   NULL                  COMMENT '链路请求ID',
    user_id      BIGINT        NULL                  COMMENT '调用者用户ID',
    user_name    VARCHAR(128)  NULL                  COMMENT '调用者名称快照',
    tenant_id    VARCHAR(12)   NULL                  COMMENT '租户ID',
    tool_id      BIGINT        NULL                  COMMENT '工具ID快照（引用 t_mcp_tool.id）',
    tool_code    VARCHAR(64)   NOT NULL              COMMENT '工具编码快照',
    tool_name    VARCHAR(128)  NULL                  COMMENT '工具名称快照',
    api_key_id   BIGINT        NULL                  COMMENT '调用所用API Key ID',
    client_name  VARCHAR(64)   NULL                  COMMENT 'MCP客户端标识',
    user_agent   VARCHAR(512)  NULL                  COMMENT '原始User-Agent',
    args_summary VARCHAR(1024) NULL                  COMMENT '脱敏后的参数摘要JSON',
    decision     VARCHAR(8)    NOT NULL              COMMENT '授权决策 allow/deny',
    deny_reason  VARCHAR(512)  NULL                  COMMENT '拒绝原因，仅deny时有值',
    http_status  INT           NULL                  COMMENT '上游HTTP状态码',
    error_code   VARCHAR(64)   NULL                  COMMENT '执行失败错误码',
    error_message VARCHAR(512) NULL                  COMMENT '脱敏后的失败信息',
    response_summary VARCHAR(1024) NULL              COMMENT '脱敏、截断后的返回摘要，不保存完整响应',
    response_size_bytes BIGINT NULL                  COMMENT '返回内容字节数',
    response_hash CHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL
                                                      COMMENT '返回内容SHA-256摘要',
    duration_ms  INT           NULL                  COMMENT '调用耗时（毫秒）',
    create_time  DATETIME      NULL                  COMMENT '发生时间',
    PRIMARY KEY (id),
    KEY idx_mcp_call_request (request_id),
    KEY idx_mcp_call_tenant_time (tenant_id, create_time),
    KEY idx_mcp_call_user_time (user_id, create_time),
    KEY idx_mcp_call_tool_time (tool_id, create_time),
    KEY idx_mcp_call_api_key (api_key_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci
  COMMENT = 'MCP工具调用审计';


-- =============================================================================
-- 5. 租户插件白名单（配置项，非 SQL 数据）
-- -----------------------------------------------------------------------------
-- 加入 sys.tenant.tables：
--   t_mcp_role_tool
--
-- 加入 sys.tenant.ignore-tables（API Key 认证需要按全局唯一 key_hash 检索）：
--   t_mcp_user_api_key
--
-- 不加入：
--   t_mcp_tool      平台级工具目录
--   t_mcp_call_log  允许系统管理员跨租户查询，业务查询层显式追加 tenant_id
-- =============================================================================


-- =============================================================================
-- 6. 建表后自检
-- =============================================================================
-- SHOW CREATE TABLE t_mcp_tool;
-- SHOW CREATE TABLE t_mcp_role_tool;
-- SHOW CREATE TABLE t_mcp_user_api_key;
-- SHOW CREATE TABLE t_mcp_call_log;
