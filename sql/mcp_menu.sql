-- =============================================================================
-- JYCloud 平台级 MCP 工具管理菜单
-- -----------------------------------------------------------------------------
-- clientId=1111（setting）。工具目录为平台级数据，仅平台超级管理员维护。
-- API Key、调用审计和角色工具授权属于租户级功能，见 ucenter_mcp_menu.sql。
-- 脚本可重复执行。
-- =============================================================================

INSERT INTO t_menu
    (menu_id, client_id, parent_id, menu_title, menu_name, path, component, perms,
     icon, category, hide, sort, status, create_uid, create_time, update_uid, update_time,
     delete_flag, delete_time, delete_uid)
VALUES
    (9100, '1111', 0, 'MCP工具管理', 'McpToolManagement', '/setting/mcp',
     'setting/mcp/index', '', 'cloud', 0, 0, 90, 1, 0, NOW(), 0, NOW(), 0, NULL, NULL),
    (9101, '1111', 9100, '查看MCP工具', '', NULL, NULL,
     'jy-mcp:mcp-tool:view', NULL, 1, 0, 0, 1, 0, NOW(), 0, NOW(), 0, NULL, NULL),
    (9102, '1111', 9100, '维护MCP工具', '', NULL, NULL,
     'jy-mcp:mcp-tool:edit', NULL, 1, 0, 0, 1, 0, NOW(), 0, NOW(), 0, NULL, NULL),
    (9103, '1111', 8, '分配管理员MCP工具', '', NULL, NULL,
     'jy-mcp:mcp-role-tool:edit', NULL, 1, 0, 0, 1, 0, NOW(), 0, NOW(), 0, NULL, NULL)
ON DUPLICATE KEY UPDATE
    menu_title = VALUES(menu_title),
    menu_name = VALUES(menu_name),
    path = VALUES(path),
    component = VALUES(component),
    perms = VALUES(perms),
    icon = VALUES(icon),
    hide = VALUES(hide),
    sort = VALUES(sort),
    status = VALUES(status),
    update_time = NOW(),
    delete_flag = 0;

-- 平台超级管理员：查看和维护全局工具目录
INSERT INTO t_role_menu (menu_id, role_id)
SELECT m.menu_id, r.role_id
FROM t_menu m
JOIN t_role r ON r.role_name = 'super_admin'
             AND r.readonly = 1
             AND r.status = 1
             AND r.delete_flag = 0
WHERE m.menu_id BETWEEN 9100 AND 9103
  AND m.delete_flag = 0
  AND NOT EXISTS (
      SELECT 1 FROM t_role_menu rm
      WHERE rm.menu_id = m.menu_id AND rm.role_id = r.role_id
  );

-- 清理旧版脚本误放到 setting 的租户级 API Key、审计权限。
DELETE rm
FROM t_role_menu rm
JOIN t_menu m ON m.menu_id = rm.menu_id
WHERE m.client_id = '1111'
  AND m.menu_id BETWEEN 9104 AND 9107;

-- setting 的全局工具管理和管理员角色 MCP 工具绑定只属于平台超级管理员。
DELETE rm
FROM t_role_menu rm
JOIN t_menu m ON m.menu_id = rm.menu_id
JOIN t_role r ON r.role_id = rm.role_id
WHERE m.client_id = '1111'
  AND m.menu_id BETWEEN 9100 AND 9103
  AND r.role_name = 'tenant_admin';

UPDATE t_menu
SET delete_flag = 1,
    delete_time = NOW(3),
    status = 0,
    update_time = NOW()
WHERE client_id = '1111'
  AND menu_id BETWEEN 9104 AND 9107
  AND delete_flag = 0;
