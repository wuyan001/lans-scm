-- Seed menu entry for HYC sync configuration under System Management
-- Idempotent by menu name lookup

INSERT INTO menu (name, path, component, title, type, icon, showLink, `rank`, deleteStatus, parent_id, keepAlive, update_by)
SELECT 'IntegrationConfig', '/system/integration', NULL, '集成配置', 0, 'ep:connection', 1, 90, 0,
       COALESCE((SELECT id FROM (SELECT id FROM menu WHERE title = '系统管理' AND deleteStatus = 0 LIMIT 1) t), 0),
       0, 'system'
WHERE NOT EXISTS (SELECT 1 FROM menu WHERE name = 'IntegrationConfig' AND deleteStatus = 0);

INSERT INTO menu (name, path, component, title, type, icon, showLink, `rank`, deleteStatus, parent_id, keepAlive, update_by)
SELECT 'HycSyncConfig', '/system/hycsync', '/views/system/hycsync/index.vue', '好业财同步配置', 1, 'ep:refresh', 1, 1, 0,
       (SELECT id FROM (SELECT id FROM menu WHERE name = 'IntegrationConfig' AND deleteStatus = 0 LIMIT 1) t),
       0, 'system'
WHERE NOT EXISTS (SELECT 1 FROM menu WHERE name = 'HycSyncConfig' AND deleteStatus = 0);

-- Bind menus to system admin and enterprise admin roles
INSERT INTO menu_role (role_id, menu_id)
SELECT r.id, m.id
FROM role r
JOIN menu m ON m.name IN ('IntegrationConfig', 'HycSyncConfig') AND m.deleteStatus = 0
WHERE r.tag IN ('role_sys', 'role_qygly')
  AND NOT EXISTS (
    SELECT 1 FROM menu_role mr WHERE mr.role_id = r.id AND mr.menu_id = m.id
  );
