CREATE TABLE IF NOT EXISTS users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         TEXT        NOT NULL,
    password_hash TEXT        NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT users_email_key UNIQUE (email)
);

CREATE TABLE IF NOT EXISTS workspaces (
    id               BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_name   TEXT        NOT NULL,
    owner_id         BIGINT      NOT NULL,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_note_number INTEGER     NOT NULL DEFAULT 0,
    CONSTRAINT workspaces_created_by_workspace_name_key UNIQUE (owner_id, workspace_name),
    CONSTRAINT workspaces_last_note_number_check CHECK (last_note_number >= 0),
    CONSTRAINT workspaces_created_by_fkey
        FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS workspace_members (
    workspace_id BIGINT      NOT NULL,
    user_id      BIGINT      NOT NULL,
    user_role    TEXT        NOT NULL,
    joined_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (workspace_id, user_id),
    CONSTRAINT workspace_members_user_role_check
        CHECK (user_role IN ('read_only', 'editor', 'admin', 'owner')),
    CONSTRAINT workspace_members_user_id_fkey
        FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT workspace_members_workspace_id_fkey
        FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS notes (
    id              BIGINT      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_id    BIGINT      NOT NULL,
    title           TEXT        NOT NULL,
    body            TEXT        NOT NULL DEFAULT '',
    description     TEXT,
    deadline        TIMESTAMPTZ,
    priority        SMALLINT    NOT NULL DEFAULT 1,
    status          TEXT        NOT NULL DEFAULT 'not_started',
    created_by      BIGINT      NOT NULL,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_updated_by BIGINT,
    note_number     INTEGER     NOT NULL,
    CONSTRAINT notes_note_number_unique UNIQUE (workspace_id, note_number),
    CONSTRAINT notes_note_number_check CHECK (note_number > 0),
    CONSTRAINT notes_priority_check CHECK (priority IN (1, 2, 3)),
    CONSTRAINT notes_status_check
        CHECK (status IN ('not_started', 'in_progress', 'completed')),
    CONSTRAINT notes_created_by_fkey
        FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT notes_workspace_id_fkey
        FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS tags (
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    workspace_id BIGINT NOT NULL,
    tag_name     TEXT   NOT NULL,
    CONSTRAINT tags_workspace_id_tag_name_key UNIQUE (workspace_id, tag_name),
    CONSTRAINT tags_workspace_id_fkey
        FOREIGN KEY (workspace_id) REFERENCES workspaces (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS note_tags (
    note_id BIGINT NOT NULL,
    tag_id  BIGINT NOT NULL,
    PRIMARY KEY (note_id, tag_id),
    CONSTRAINT note_tags_note_id_fkey
        FOREIGN KEY (note_id) REFERENCES notes (id) ON DELETE CASCADE,
    CONSTRAINT note_tags_tag_id_fkey
        FOREIGN KEY (tag_id) REFERENCES tags (id) ON DELETE CASCADE
);

-- Secondary indexes (CREATE INDEX IF NOT EXISTS)
CREATE INDEX IF NOT EXISTS notes_workspace_id_index ON notes (workspace_id);
CREATE INDEX IF NOT EXISTS notes_workspace_status_deadline_index
    ON notes (workspace_id, status, deadline);
CREATE INDEX IF NOT EXISTS tags_workspace_id_index ON tags (workspace_id);
CREATE INDEX IF NOT EXISTS note_tags_tag_id_index ON note_tags (tag_id);
