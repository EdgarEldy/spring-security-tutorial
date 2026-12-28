-- Uniqueness rules that only the application checked, and the bootstrap data without
-- which no account can ever be an administrator on a fresh database.

CREATE UNIQUE INDEX idx_roles_role_name_lower ON roles (LOWER(role_name));
CREATE UNIQUE INDEX idx_permissions_resource_action_lower ON permissions (LOWER(resource), LOWER(action));

INSERT INTO roles (role_name)
SELECT v.name FROM (VALUES ('ADMIN'), ('USER')) AS v(name)
WHERE NOT EXISTS (SELECT 1 FROM roles r WHERE LOWER(r.role_name) = LOWER(v.name));

INSERT INTO permissions (resource, action)
SELECT v.resource, v.action FROM (VALUES ('USER', 'DELETE'), ('USER', 'LOCK')) AS v(resource, action)
WHERE NOT EXISTS (
    SELECT 1 FROM permissions p
    WHERE LOWER(p.resource) = LOWER(v.resource) AND LOWER(p.action) = LOWER(v.action));

INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON UPPER(p.resource) = 'USER' AND UPPER(p.action) IN ('DELETE', 'LOCK')
WHERE UPPER(r.role_name) = 'ADMIN'
ON CONFLICT DO NOTHING;
