-- =============================================================================
-- 智能体中心菜单与按钮权限
-- -----------------------------------------------------------------------------
-- clientId=7719，应用名称：智能体中心
-- 页面组件对应前端 src/pages/agent 目录
-- 脚本可重复执行，不修改其它应用菜单
-- =============================================================================

-- t_menu.client_id 使用 utf8mb4_unicode_ci；显式声明变量排序规则，
-- 避免连接默认 utf8mb4_0900_ai_ci 时出现 Illegal mix of collations。
SET @agent_client_id = _utf8mb4'7719' COLLATE utf8mb4_unicode_ci;

-- 页面菜单直接作为应用侧边栏的顶级菜单，parent_id=0。
-- 应用名称由顶部应用切换器展示，不重复创建“智能体中心”根菜单。
INSERT INTO t_menu
    (client_id, parent_id, menu_title, menu_name, path, component, perms,
     icon, category, hide, sort, status, create_uid, create_time,
     update_uid, update_time, delete_flag)
SELECT @agent_client_id, 0,
       new_menu.menu_title, new_menu.menu_name, new_menu.path,
       new_menu.component, NULL, new_menu.icon, 0, new_menu.hide,
       new_menu.sort, 1, 1, NOW(), 1, NOW(), 0
FROM (
    SELECT '我的智能体' AS menu_title, 'AgentHome' AS menu_name,
           '/agent/home' AS path, 'agent/home/index' AS component,
           'view-list' AS icon, 0 AS hide, 10 AS sort
    UNION ALL
    SELECT '智能体管理', 'AgentManagementDirectory', '/agent/admin',
           NULL, 'user-avatar', 0, 50
    UNION ALL
    SELECT '模型配置', 'AgentModelConfig', '/agent/admin/model-config',
           'agent/admin/model-config/index', 'setting', 0, 60
    UNION ALL
    SELECT '智能体授权', 'AgentGrant', '/agent/admin/grants',
           'agent/admin/grant/index', 'secured', 0, 70
    UNION ALL
    SELECT '运行审计', 'AgentAudit', '/agent/admin/audit',
           'agent/admin/audit/index', 'file-search', 0, 80
) new_menu
WHERE NOT EXISTS (
      SELECT 1
      FROM t_menu existing_menu
      WHERE existing_menu.client_id = @agent_client_id
        AND existing_menu.path = new_menu.path
        AND existing_menu.delete_flag = 0
  );

SET @agent_management_directory_id = (
    SELECT menu_id FROM t_menu
    WHERE client_id = @agent_client_id AND path = '/agent/admin' AND delete_flag = 0
    ORDER BY menu_id LIMIT 1
);

-- 兼容历史菜单：/agent/admin 作为目录，智能体列表和隐藏配置页统一挂到目录下。
UPDATE t_menu
SET menu_title = '智能体管理',
    menu_name = 'AgentManagementDirectory',
    component = NULL,
    icon = 'user-avatar',
    parent_id = 0,
    hide = 0,
    sort = 50,
    category = 0,
    perms = NULL,
    update_uid = 1,
    update_time = NOW()
WHERE menu_id = @agent_management_directory_id;

UPDATE t_menu
SET menu_title = '智能体列表',
    menu_name = 'AgentManagement',
    parent_id = @agent_management_directory_id,
    component = 'agent/admin/agent/index',
    icon = NULL,
    hide = 0,
    sort = 1,
    category = 0,
    perms = NULL,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND path = '/agent/admin/agents'
  AND category = 0
  AND delete_flag = 0;

UPDATE t_menu
SET menu_title = 'Agent 配置',
    menu_name = 'AgentConfigStudio',
    parent_id = @agent_management_directory_id,
    component = 'agent/admin/agent/studio/index',
    icon = NULL,
    hide = 1,
    sort = 2,
    category = 0,
    perms = NULL,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND path = '/agent/admin/agents/studio'
  AND category = 0
  AND delete_flag = 0;

-- 兼容历史菜单名称
UPDATE t_menu
SET menu_title = '我的智能体',
    sort = 10,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND path = '/agent/home'
  AND category = 0
  AND delete_flag = 0;

-- 统一运行审计图标，兼容已存在的菜单数据。
UPDATE t_menu
SET menu_name = 'AgentAudit',
    icon = 'file-search',
    parent_id = 0,
    hide = 0,
    sort = 80,
    category = 0,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND path = '/agent/admin/audit'
  AND category = 0
  AND delete_flag = 0;

UPDATE t_menu
SET parent_id = 0,
    hide = 0,
    sort = 60,
    category = 0,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND path = '/agent/admin/model-config'
  AND category = 0
  AND delete_flag = 0;

UPDATE t_menu
SET parent_id = 0,
    hide = 0,
    sort = 70,
    category = 0,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND path = '/agent/admin/grants'
  AND category = 0
  AND delete_flag = 0;

-- “智能体列表”和“Agent配置”是同级子页面；配置页隐藏在侧边栏中。
INSERT INTO t_menu
    (client_id, parent_id, menu_title, menu_name, path, component, perms,
     icon, category, hide, sort, status, create_uid, create_time,
     update_uid, update_time, delete_flag)
SELECT @agent_client_id, @agent_management_directory_id,
       new_menu.menu_title, new_menu.menu_name, new_menu.path,
       new_menu.component, NULL, NULL, 0, new_menu.hide,
       new_menu.sort, 1, 1, NOW(), 1, NOW(), 0
FROM (
    SELECT '运营概览' AS menu_title, 'AgentOperations' AS menu_name,
           '/agent/admin/operations' AS path,
           'agent/admin/operations/index' AS component,
           0 AS hide, 0 AS sort
    UNION ALL
    SELECT '智能体列表', 'AgentManagement',
           '/agent/admin/agents' AS path,
           'agent/admin/agent/index' AS component,
           0, 1
    UNION ALL
    SELECT 'Agent配置', 'AgentConfigStudio',
           '/agent/admin/agents/studio',
           'agent/admin/agent/studio/index', 1, 2
) new_menu
WHERE @agent_management_directory_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM t_menu existing_menu
      WHERE existing_menu.client_id = @agent_client_id
        AND existing_menu.path = new_menu.path
        AND existing_menu.delete_flag = 0
  );

-- 页面菜单ID，用于挂载按钮权限
SET @agent_home_menu_id = (
    SELECT menu_id FROM t_menu
    WHERE client_id = @agent_client_id AND path = '/agent/home' AND delete_flag = 0
    ORDER BY menu_id LIMIT 1
);
SET @agent_management_menu_id = (
    SELECT menu_id FROM t_menu
    WHERE client_id = @agent_client_id AND path = '/agent/admin/agents' AND delete_flag = 0
    ORDER BY menu_id LIMIT 1
);
SET @agent_model_config_menu_id = (
    SELECT menu_id FROM t_menu
    WHERE client_id = @agent_client_id AND path = '/agent/admin/model-config' AND delete_flag = 0
    ORDER BY menu_id LIMIT 1
);
SET @agent_grant_menu_id = (
    SELECT menu_id FROM t_menu
    WHERE client_id = @agent_client_id AND path = '/agent/admin/grants' AND delete_flag = 0
    ORDER BY menu_id LIMIT 1
);
SET @agent_audit_menu_id = (
    SELECT menu_id FROM t_menu
    WHERE client_id = @agent_client_id AND path = '/agent/admin/audit' AND delete_flag = 0
    ORDER BY menu_id LIMIT 1
);

-- 按钮权限
INSERT INTO t_menu
    (client_id, parent_id, menu_title, menu_name, path, component, perms,
     icon, category, hide, sort, status, create_uid, create_time,
     update_uid, update_time, delete_flag)
SELECT @agent_client_id, new_menu.parent_id,
       new_menu.menu_title, new_menu.menu_name, '', NULL, new_menu.perms,
       NULL, 1, 0, new_menu.sort, 1, 1, NOW(), 1, NOW(), 0
FROM (
    SELECT @agent_home_menu_id AS parent_id,
           '使用智能体' AS menu_title, 'AgentUse' AS menu_name,
           'jy-agent:agent:use' AS perms, 1 AS sort
    UNION ALL
    SELECT @agent_management_menu_id, '查看智能体', 'AgentView',
           'jy-agent:agent:view', 1
    UNION ALL
    SELECT @agent_management_menu_id, '编辑智能体', 'AgentEdit',
           'jy-agent:agent:edit', 2
    UNION ALL
    SELECT @agent_management_menu_id, '发布智能体', 'AgentPublish',
           'jy-agent:agent:publish', 3
    UNION ALL
    SELECT @agent_model_config_menu_id, '查看模型配置', 'AgentModelConfigView',
           'jy-agent:model-config:view', 1
    UNION ALL
    SELECT @agent_model_config_menu_id, '编辑模型配置', 'AgentModelConfigEdit',
           'jy-agent:model-config:edit', 2
    UNION ALL
    SELECT @agent_model_config_menu_id, '发布模型配置', 'AgentModelConfigPublish',
           'jy-agent:model-config:publish', 3
    UNION ALL
    SELECT @agent_grant_menu_id, '配置智能体授权', 'AgentGrantEdit',
           'jy-agent:agent-grant:edit', 1
    UNION ALL
    SELECT @agent_audit_menu_id, '查看运行审计', 'AgentAuditView',
           'jy-agent:audit:view', 1
) new_menu
WHERE new_menu.parent_id IS NOT NULL
  AND NOT EXISTS (
      SELECT 1
      FROM t_menu existing_menu
      WHERE existing_menu.client_id = @agent_client_id
        AND existing_menu.perms = new_menu.perms
        AND existing_menu.delete_flag = 0
  );

-- 会话工作区使用前端固定路由，不进入动态菜单，清理历史菜单配置
UPDATE t_menu
SET delete_flag = 1,
    delete_time = NOW(3),
    delete_uid = 1,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND path = '/agent/chat'
  AND category = 0
  AND delete_flag = 0;

-- “我的会话”只按当前用户隔离，不设置按钮权限码；清理历史“查看会话”按钮。
-- 我的会话是“我的智能体”的固定静态子页面，清理历史动态页面菜单。
UPDATE t_menu
SET delete_flag = 1,
    delete_time = NOW(3),
    delete_uid = 1,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND path = '/agent/sessions'
  AND category = 0
  AND delete_flag = 0;

UPDATE t_menu
SET delete_flag = 1,
    delete_time = NOW(3),
    delete_uid = 1,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND perms = 'jy-agent:session:view'
  AND category = 1
  AND delete_flag = 0;

-- “我的项目”是“我的智能体”的固定静态子页面，清理历史动态页面菜单和按钮权限。
UPDATE t_menu
SET delete_flag = 1,
    delete_time = NOW(3),
    delete_uid = 1,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND path = '/agent/projects'
  AND category = 0
  AND delete_flag = 0;

UPDATE t_menu
SET delete_flag = 1,
    delete_time = NOW(3),
    delete_uid = 1,
    update_uid = 1,
    update_time = NOW()
WHERE client_id = @agent_client_id
  AND perms = 'jy-agent:project-context:manage'
  AND category = 1
  AND delete_flag = 0;

-- 录完后的菜单核对
-- SELECT menu_id, parent_id, menu_title, menu_name, path, component, perms,
--        icon, category, hide, sort, status
-- FROM t_menu
-- WHERE client_id = '7719' AND delete_flag = 0
-- ORDER BY parent_id, category, sort, menu_id;
