-- ZenZone - temel sema (3NF)

CREATE TABLE role (
    role_id      SMALLSERIAL PRIMARY KEY,
    name         VARCHAR(30) NOT NULL UNIQUE,
    description  VARCHAR(255)
);

CREATE TABLE app_user (
    user_id        BIGSERIAL PRIMARY KEY,
    username       VARCHAR(50) NOT NULL,
    email          VARCHAR(255) NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    full_name      VARCHAR(100) NOT NULL,
    role_id        SMALLINT NOT NULL REFERENCES role(role_id),
    is_active      BOOLEAN NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_app_user_username_lower ON app_user (lower(username));
CREATE UNIQUE INDEX ux_app_user_email_lower ON app_user (lower(email));
CREATE INDEX ix_app_user_role ON app_user (role_id);

CREATE TABLE category (
    category_id   BIGSERIAL PRIMARY KEY,
    user_id       BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
    name          VARCHAR(60) NOT NULL,
    color         VARCHAR(7) NOT NULL DEFAULT '#4f46e5',
    description   VARCHAR(255),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_category_color CHECK (color ~ '^#[0-9A-Fa-f]{6}$'),
    CONSTRAINT uq_category_id_user UNIQUE (category_id, user_id)
);

CREATE UNIQUE INDEX ux_category_user_name_lower ON category (user_id, lower(name));
CREATE INDEX ix_category_user ON category (user_id);

CREATE TABLE tag (
    tag_id       BIGSERIAL PRIMARY KEY,
    user_id      BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
    name         VARCHAR(50) NOT NULL,
    color        VARCHAR(7) NOT NULL DEFAULT '#64748b',
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_tag_color CHECK (color ~ '^#[0-9A-Fa-f]{6}$')
);

CREATE UNIQUE INDEX ux_tag_user_name_lower ON tag (user_id, lower(name));
CREATE INDEX ix_tag_user ON tag (user_id);

CREATE TABLE agenda_event (
    event_id      BIGSERIAL PRIMARY KEY,
    user_id       BIGINT NOT NULL REFERENCES app_user(user_id) ON DELETE CASCADE,
    category_id   BIGINT,
    title         VARCHAR(150) NOT NULL,
    description   TEXT,
    location      VARCHAR(200),
    starts_at     TIMESTAMPTZ NOT NULL,
    ends_at       TIMESTAMPTZ NOT NULL,
    status        VARCHAR(20) NOT NULL DEFAULT 'PLANNED',
    priority      SMALLINT NOT NULL DEFAULT 2,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ck_event_time CHECK (ends_at > starts_at),
    CONSTRAINT ck_event_status CHECK (status IN ('PLANNED', 'DONE', 'CANCELLED')),
    CONSTRAINT ck_event_priority CHECK (priority BETWEEN 1 AND 3),
    CONSTRAINT fk_event_category_owner
        FOREIGN KEY (category_id, user_id)
        REFERENCES category(category_id, user_id)
        ON DELETE SET NULL (category_id)
);

CREATE INDEX ix_event_user_start ON agenda_event (user_id, starts_at);
CREATE INDEX ix_event_category ON agenda_event (category_id);
CREATE INDEX ix_event_status ON agenda_event (status);

CREATE TABLE event_tag (
    event_id  BIGINT NOT NULL REFERENCES agenda_event(event_id) ON DELETE CASCADE,
    tag_id    BIGINT NOT NULL REFERENCES tag(tag_id) ON DELETE CASCADE,
    PRIMARY KEY (event_id, tag_id)
);

CREATE INDEX ix_event_tag_tag ON event_tag (tag_id);

CREATE TABLE reminder (
    reminder_id   BIGSERIAL PRIMARY KEY,
    event_id      BIGINT NOT NULL REFERENCES agenda_event(event_id) ON DELETE CASCADE,
    remind_at     TIMESTAMPTZ NOT NULL,
    message       VARCHAR(255),
    is_sent       BOOLEAN NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT ux_reminder_event_time UNIQUE (event_id, remind_at)
);

CREATE INDEX ix_reminder_event ON reminder (event_id);
CREATE INDEX ix_reminder_due ON reminder (remind_at) WHERE is_sent = FALSE;

CREATE TABLE audit_log (
    audit_id      BIGSERIAL PRIMARY KEY,
    table_name    VARCHAR(60) NOT NULL,
    operation     CHAR(1) NOT NULL,
    record_id     BIGINT NOT NULL,
    changed_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    old_values    JSONB,
    new_values    JSONB,
    CONSTRAINT ck_audit_operation CHECK (operation IN ('I', 'U', 'D'))
);

CREATE INDEX ix_audit_changed_at ON audit_log (changed_at DESC);
CREATE INDEX ix_audit_table_operation ON audit_log (table_name, operation);
