-- ============================================================================
-- Dummy seed data (development only)
-- Populated by SchemaInitializer when config.populate() is true.
-- Idempotent: uses ON CONFLICT DO NOTHING so re-running against an already
-- seeded database is a no-op.
-- ============================================================================

-- Users (password hash is a placeholder; not a real hash — login with these
-- will fail, which is fine for dev).
INSERT INTO users (email, password_hash) VALUES
    ('alice@example.com', 'argon2id:params:salt:hash'),
    ('bob@example.com',   'argon2id:params:salt:hash'),
    ('carol@example.com', 'argon2id:params:salt:hash')
ON CONFLICT (email) DO NOTHING;

-- Workspaces. Look up owner by email so IDs are assigned by the sequence.
INSERT INTO workspaces (workspace_name, owner_id, last_note_number)
SELECT 'school', u.id, 2
FROM users u WHERE u.email = 'alice@example.com'
ON CONFLICT (owner_id, workspace_name) DO NOTHING;

INSERT INTO workspaces (workspace_name, owner_id, last_note_number)
SELECT 'personal', u.id, 1
FROM users u WHERE u.email = 'alice@example.com'
ON CONFLICT (owner_id, workspace_name) DO NOTHING;

INSERT INTO workspaces (workspace_name, owner_id, last_note_number)
SELECT 'work', u.id, 0
FROM users u WHERE u.email = 'bob@example.com'
ON CONFLICT (owner_id, workspace_name) DO NOTHING;

-- Membership: alice owns 'school' and 'personal', bob owns 'work'.
-- Add alice as admin on bob's workspace so there's a non-trivial member list.
INSERT INTO workspace_members (workspace_id, user_id, user_role)
SELECT w.id, u.id, 'owner'
FROM workspaces w JOIN users u ON u.id = w.owner_id
ON CONFLICT (workspace_id, user_id) DO NOTHING;

INSERT INTO workspace_members (workspace_id, user_id, user_role)
SELECT w.id, u.id, 'admin'
FROM workspaces w, users u
WHERE w.workspace_name = 'work' AND u.email = 'alice@example.com'
ON CONFLICT (workspace_id, user_id) DO NOTHING;

INSERT INTO workspace_members (workspace_id, user_id, user_role)
SELECT w.id, u.id, 'editor'
FROM workspaces w, users u
WHERE w.workspace_name = 'school' AND u.email = 'bob@example.com'
ON CONFLICT (workspace_id, user_id) DO NOTHING;

-- Notes for alice's 'school' workspace (note_numbers 1 and 2, matching last_note_number).
INSERT INTO notes (workspace_id, note_number, title, body, description, deadline,
                   priority, status, created_by, last_updated_by)
SELECT w.id, 1, 'Coursework plan',
       E'Sprint 1: schema and DAOs\nSprint 2: servlets and JSPs\nSprint 3: tests',
       'Outline of the three sprints', now() + interval '14 days',
       3, 'in_progress', u.id, u.id
FROM workspaces w, users u
WHERE w.workspace_name = 'school' AND u.email = 'alice@example.com'
ON CONFLICT (workspace_id, note_number) DO NOTHING;

INSERT INTO notes (workspace_id, note_number, title, body, description, deadline,
                   priority, status, created_by, last_updated_by)
SELECT w.id, 2, 'Exam dates',
       'Monday: math\nWednesday: physics',
       NULL, NULL,
       2, 'not_started', u.id, u.id
FROM workspaces w, users u
WHERE w.workspace_name = 'school' AND u.email = 'alice@example.com'
ON CONFLICT (workspace_id, note_number) DO NOTHING;

-- Notes for alice's 'personal' workspace.
INSERT INTO notes (workspace_id, note_number, title, body, description, deadline,
                   priority, status, created_by, last_updated_by)
SELECT w.id, 1, 'Groceries',
       'milk, eggs, bread',
       NULL, NULL,
       1, 'not_started', u.id, u.id
FROM workspaces w, users u
WHERE w.workspace_name = 'personal' AND u.email = 'alice@example.com'
ON CONFLICT (workspace_id, note_number) DO NOTHING;

-- Tags on the school workspace.
INSERT INTO tags (workspace_id, tag_name)
SELECT w.id, 'urgent'
FROM workspaces w WHERE w.workspace_name = 'school'
ON CONFLICT (workspace_id, tag_name) DO NOTHING;

INSERT INTO tags (workspace_id, tag_name)
SELECT w.id, 'coursework'
FROM workspaces w WHERE w.workspace_name = 'school'
ON CONFLICT (workspace_id, tag_name) DO NOTHING;

-- Attach the 'urgent' tag to the Coursework plan note.
INSERT INTO note_tags (note_id, tag_id)
SELECT n.id, t.id
FROM notes n, tags t, workspaces w
WHERE n.workspace_id = w.id
  AND t.workspace_id = w.id
  AND w.workspace_name = 'school'
  AND n.note_number = 1
  AND t.tag_name = 'urgent'
ON CONFLICT (note_id, tag_id) DO NOTHING;
