-- =============================================================================
-- 用户中心 MCP 前端菜单与按钮权限
-- -----------------------------------------------------------------------------
-- clientId=1112。页面组件：user-center/mcp/index
-- 脚本可重复执行，不修改其它应用菜单。
-- =============================================================================

-- MCP 管理页面
-- 兼容早期使用 mcp:* 权限码的菜单数据
UPDATE t_menu
SET perms = CASE
        WHEN perms LIKE 'mcp:tool:%' THEN CONCAT('jy-mcp:mcp-tool:', SUBSTRING(perms, 10))
        WHEN perms LIKE 'mcp:role:%' THEN CONCAT('jy-mcp:mcp-role-tool:', SUBSTRING(perms, 10))
        WHEN perms LIKE 'mcp:key:%' THEN CONCAT('jy-mcp:mcp-api-key:', SUBSTRING(perms, 9))
        WHEN perms LIKE 'mcp:log:%' THEN CONCAT('jy-mcp:mcp-call-log:', SUBSTRING(perms, 9))
    END,
    update_time = NOW()
WHERE perms IN (
    'mcp:tool:view', 'mcp:tool:edit', 'mcp:role:edit', 'mcp:key:view',
    'mcp:key:edit', 'mcp:key:reveal', 'mcp:log:view'
)
  AND client_id IN ('1111', '1112');

INSERT INTO t_menu
    (client_id, parent_id, menu_title, menu_name, path, component, perms,
     icon, category, hide, sort, status, create_uid, create_time, update_uid, update_time, delete_flag)
SELECT '1112', 0, 'MCP管理', 'UcenterMcp', '/user-center/mcp', 'user-center/mcp/index', NULL,
       'cloud', 0, 0, 4, 1, 1, NOW(), 1, NOW(), 0
WHERE NOT EXISTS (
    SELECT 1 FROM t_menu
    WHERE client_id = '1112'
      AND path = '/user-center/mcp'
      AND delete_flag = 0
);

SET @ucenter_mcp_menu_id = (
    SELECT menu_id FROM t_menu
    WHERE client_id = '1112' AND path = '/user-center/mcp' AND delete_flag = 0
    ORDER BY menu_id LIMIT 1
);

SET @ucenter_role_menu_id = (
    SELECT menu_id FROM t_menu
    WHERE client_id = '1112' AND path = '/user-center/role' AND delete_flag = 0
    ORDER BY menu_id LIMIT 1
);

-- API Key 和审计页面按钮
INSERT INTO t_menu
    (client_id, parent_id, menu_title, menu_name, path, component, perms,
     icon, category, hide, sort, status, create_uid, create_time, update_uid, update_time, delete_flag)
SELECT '1112', @ucenter_mcp_menu_id, '查看API Key', '', '', NULL, 'jy-mcp:mcp-api-key:view',
       NULL, 1, 0, 1, 1, 1, NOW(), 1, NOW(), 0
WHERE NOT EXISTS (
    SELECT 1 FROM t_menu
    WHERE client_id = '1112' AND perms = 'jy-mcp:mcp-api-key:view' AND delete_flag = 0
);

INSERT INTO t_menu
    (client_id, parent_id, menu_title, menu_name, path, component, perms,
     icon, category, hide, sort, status, create_uid, create_time, update_uid, update_time, delete_flag)
SELECT '1112', @ucenter_mcp_menu_id, '维护API Key', '', '', NULL, 'jy-mcp:mcp-api-key:edit',
       NULL, 1, 0, 2, 1, 1, NOW(), 1, NOW(), 0
WHERE NOT EXISTS (
    SELECT 1 FROM t_menu
    WHERE client_id = '1112' AND perms = 'jy-mcp:mcp-api-key:edit' AND delete_flag = 0
);

INSERT INTO t_menu
    (client_id, parent_id, menu_title, menu_name, path, component, perms,
     icon, category, hide, sort, status, create_uid, create_time, update_uid, update_time, delete_flag)
SELECT '1112', @ucenter_mcp_menu_id, '查看API Key明文', '', '', NULL, 'jy-mcp:mcp-api-key:reveal',
       NULL, 1, 0, 3, 1, 1, NOW(), 1, NOW(), 0
WHERE NOT EXISTS (
    SELECT 1 FROM t_menu
    WHERE client_id = '1112' AND perms = 'jy-mcp:mcp-api-key:reveal' AND delete_flag = 0
);

INSERT INTO t_menu
    (client_id, parent_id, menu_title, menu_name, path, component, perms,
     icon, category, hide, sort, status, create_uid, create_time, update_uid, update_time, delete_flag)
SELECT '1112', @ucenter_mcp_menu_id, '查看MCP审计', '', '', NULL, 'jy-mcp:mcp-call-log:view',
       NULL, 1, 0, 4, 1, 1, NOW(), 1, NOW(), 0
WHERE NOT EXISTS (
    SELECT 1 FROM t_menu
    WHERE client_id = '1112' AND perms = 'jy-mcp:mcp-call-log:view' AND delete_flag = 0
);

-- 角色页 MCP 工具授权按钮
INSERT INTO t_menu
    (client_id, parent_id, menu_title, menu_name, path, component, perms,
     icon, category, hide, sort, status, create_uid, create_time, update_uid, update_time, delete_flag)
SELECT '1112', @ucenter_role_menu_id, '分配MCP工具', '', '', NULL, 'jy-mcp:mcp-role-tool:edit',
       NULL, 1, 0, 4, 1, 1, NOW(), 1, NOW(), 0
WHERE NOT EXISTS (
    SELECT 1 FROM t_menu
    WHERE client_id = '1112' AND perms = 'jy-mcp:mcp-role-tool:edit' AND delete_flag = 0
);

-- 将 MCP 页面和按钮授予所有租户管理员及超级管理员
INSERT INTO t_role_menu (menu_id, role_id)
SELECT m.menu_id, r.role_id
FROM t_menu m
JOIN t_role r ON r.role_name IN ('tenant_admin', 'super_admin')
             AND r.readonly = 1
             AND r.status = 1
             AND r.delete_flag = 0
WHERE m.client_id = '1112'
  AND m.delete_flag = 0
  AND (
      m.path = '/user-center/mcp'
      OR m.perms IN (
          'jy-mcp:mcp-api-key:view', 'jy-mcp:mcp-api-key:edit',
          'jy-mcp:mcp-api-key:reveal', 'jy-mcp:mcp-call-log:view',
          'jy-mcp:mcp-role-tool:edit'
      )
  )
  AND NOT EXISTS (
      SELECT 1 FROM t_role_menu rm
      WHERE rm.menu_id = m.menu_id AND rm.role_id = r.role_id
  );
