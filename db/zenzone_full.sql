-- ============================================================================
-- ZenZone - Tam veritabani kurulum betigi (pgAdmin uyumlu)
-- ============================================================================
-- Bu dosya db/00_reset.sql, db/01_schema.sql, db/02_procedures.sql,
-- db/03_triggers.sql ve db/04_seed.sql dosyalarinin birlesimidir.
--
-- Kullanim:
--   1. zenzone veritabanini olusturun.
--   2. Bu dosyayi pgAdmin Query Tool'da acin ve tek script olarak calistirin.
--   3. Uygulamayi baslatin.
--
-- DIKKAT: Bu script public semasini siler ve yeniden olusturur.
-- ============================================================================

BEGIN;

-- ZenZone - veritabani sifirlama
-- Bu dosya gelistirme ortaminda semayi bastan olusturmak icin kullanilir.
-- DIKKAT: public semasindaki tum nesneleri ve verileri siler.

DROP SCHEMA IF EXISTS public CASCADE;
CREATE SCHEMA public;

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

-- ZenZone - sakli prosedurler ve rapor fonksiyonlari

-- ---------------------------------------------------------------------------
-- Etkinlik islemleri
-- ---------------------------------------------------------------------------

CREATE OR REPLACE PROCEDURE sp_create_event(
    p_user_id      BIGINT,
    p_category_id  BIGINT,
    p_title        VARCHAR,
    p_description  TEXT,
    p_location     VARCHAR,
    p_starts_at    TIMESTAMPTZ,
    p_ends_at      TIMESTAMPTZ,
    p_priority     SMALLINT,
    INOUT p_event_id BIGINT DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
BEGIN
    IF p_title IS NULL OR btrim(p_title) = '' THEN
        RAISE EXCEPTION 'Etkinlik başlığı zorunludur.';
    END IF;

    IF p_starts_at IS NULL OR p_ends_at IS NULL OR p_ends_at <= p_starts_at THEN
        RAISE EXCEPTION 'Bitiş zamanı başlangıçtan sonra olmalıdır.';
    END IF;

    IF p_priority IS NULL OR p_priority NOT BETWEEN 1 AND 3 THEN
        RAISE EXCEPTION 'Öncelik 1 ile 3 arasında olmalıdır.';
    END IF;

    IF p_category_id IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM category c
        WHERE c.category_id = p_category_id AND c.user_id = p_user_id
    ) THEN
        RAISE EXCEPTION 'Kategori bulunamadı veya bu kullanıcıya ait değil.';
    END IF;

    INSERT INTO agenda_event (
        user_id, category_id, title, description, location,
        starts_at, ends_at, priority
    )
    VALUES (
        p_user_id, p_category_id, btrim(p_title), p_description, p_location,
        p_starts_at, p_ends_at, p_priority
    )
    RETURNING event_id INTO p_event_id;
END;
$$;

CREATE OR REPLACE PROCEDURE sp_update_event(
    p_event_id     BIGINT,
    p_user_id      BIGINT,
    p_category_id  BIGINT,
    p_title        VARCHAR,
    p_description  TEXT,
    p_location     VARCHAR,
    p_starts_at    TIMESTAMPTZ,
    p_ends_at      TIMESTAMPTZ,
    p_status       VARCHAR,
    p_priority     SMALLINT
)
LANGUAGE plpgsql
AS $$
BEGIN
    IF p_title IS NULL OR btrim(p_title) = '' THEN
        RAISE EXCEPTION 'Etkinlik başlığı zorunludur.';
    END IF;

    IF p_starts_at IS NULL OR p_ends_at IS NULL OR p_ends_at <= p_starts_at THEN
        RAISE EXCEPTION 'Bitiş zamanı başlangıçtan sonra olmalıdır.';
    END IF;

    IF p_status NOT IN ('PLANNED', 'DONE', 'CANCELLED') THEN
        RAISE EXCEPTION 'Geçersiz etkinlik durumu.';
    END IF;

    IF p_priority IS NULL OR p_priority NOT BETWEEN 1 AND 3 THEN
        RAISE EXCEPTION 'Öncelik 1 ile 3 arasında olmalıdır.';
    END IF;

    IF NOT EXISTS (
        SELECT 1 FROM agenda_event e
        WHERE e.event_id = p_event_id AND e.user_id = p_user_id
    ) THEN
        RAISE EXCEPTION 'Etkinlik bulunamadı veya bu kullanıcıya ait değil.';
    END IF;

    IF p_category_id IS NOT NULL AND NOT EXISTS (
        SELECT 1 FROM category c
        WHERE c.category_id = p_category_id AND c.user_id = p_user_id
    ) THEN
        RAISE EXCEPTION 'Kategori bulunamadı veya bu kullanıcıya ait değil.';
    END IF;

    IF EXISTS (
        SELECT 1 FROM reminder r
        WHERE r.event_id = p_event_id AND r.remind_at > p_starts_at
    ) THEN
        RAISE EXCEPTION 'Etkinlik başlangıcı, mevcut hatırlatmalardan önce olamaz.';
    END IF;

    UPDATE agenda_event
    SET category_id = p_category_id,
        title       = btrim(p_title),
        description = p_description,
        location    = p_location,
        starts_at   = p_starts_at,
        ends_at     = p_ends_at,
        status      = p_status,
        priority    = p_priority
    WHERE event_id = p_event_id AND user_id = p_user_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Etkinlik bulunamadı veya bu kullanıcıya ait değil.';
    END IF;
END;
$$;

CREATE OR REPLACE PROCEDURE sp_delete_event(
    p_event_id  BIGINT,
    p_user_id   BIGINT
)
LANGUAGE plpgsql
AS $$
BEGIN
    DELETE FROM agenda_event
    WHERE event_id = p_event_id AND user_id = p_user_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Etkinlik bulunamadı veya bu kullanıcıya ait değil.';
    END IF;
END;
$$;

CREATE OR REPLACE PROCEDURE sp_set_event_status(
    p_event_id  BIGINT,
    p_user_id   BIGINT,
    p_status    VARCHAR
)
LANGUAGE plpgsql
AS $$
BEGIN
    IF p_status NOT IN ('PLANNED', 'DONE', 'CANCELLED') THEN
        RAISE EXCEPTION 'Geçersiz etkinlik durumu.';
    END IF;

    UPDATE agenda_event
    SET status = p_status
    WHERE event_id = p_event_id AND user_id = p_user_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Etkinlik bulunamadı veya bu kullanıcıya ait değil.';
    END IF;
END;
$$;

-- ---------------------------------------------------------------------------
-- Etiket islemleri
-- ---------------------------------------------------------------------------

CREATE OR REPLACE PROCEDURE sp_set_event_tags(
    p_event_id  BIGINT,
    p_user_id   BIGINT,
    p_tag_ids   BIGINT[]
)
LANGUAGE plpgsql
AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM agenda_event e
        WHERE e.event_id = p_event_id AND e.user_id = p_user_id
    ) THEN
        RAISE EXCEPTION 'Etkinlik bulunamadı veya bu kullanıcıya ait değil.';
    END IF;

    IF p_tag_ids IS NOT NULL AND EXISTS (
        SELECT 1
        FROM unnest(p_tag_ids) AS input_tag(tag_id)
        WHERE input_tag.tag_id IS NOT NULL
          AND NOT EXISTS (
              SELECT 1 FROM tag t
              WHERE t.tag_id = input_tag.tag_id AND t.user_id = p_user_id
          )
    ) THEN
        RAISE EXCEPTION 'Etiket bulunamadı veya bu kullanıcıya ait değil.';
    END IF;

    DELETE FROM event_tag WHERE event_id = p_event_id;

    IF p_tag_ids IS NOT NULL THEN
        INSERT INTO event_tag (event_id, tag_id)
        SELECT p_event_id, input_tag.tag_id
        FROM unnest(p_tag_ids) AS input_tag(tag_id)
        WHERE input_tag.tag_id IS NOT NULL
        ON CONFLICT DO NOTHING;
    END IF;
END;
$$;

-- ---------------------------------------------------------------------------
-- Hatirlatma islemleri
-- ---------------------------------------------------------------------------

CREATE OR REPLACE PROCEDURE sp_create_reminder(
    p_event_id    BIGINT,
    p_user_id     BIGINT,
    p_remind_at   TIMESTAMPTZ,
    p_message     VARCHAR,
    INOUT p_reminder_id BIGINT DEFAULT NULL
)
LANGUAGE plpgsql
AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM agenda_event e
        WHERE e.event_id = p_event_id AND e.user_id = p_user_id
    ) THEN
        RAISE EXCEPTION 'Etkinlik bulunamadı veya bu kullanıcıya ait değil.';
    END IF;

    INSERT INTO reminder (event_id, remind_at, message)
    VALUES (p_event_id, p_remind_at, p_message)
    RETURNING reminder_id INTO p_reminder_id;
END;
$$;

CREATE OR REPLACE PROCEDURE sp_update_reminder(
    p_reminder_id  BIGINT,
    p_user_id      BIGINT,
    p_remind_at    TIMESTAMPTZ,
    p_message      VARCHAR
)
LANGUAGE plpgsql
AS $$
BEGIN
    UPDATE reminder r
    SET remind_at = p_remind_at,
        message   = p_message
    FROM agenda_event e
    WHERE r.reminder_id = p_reminder_id
      AND r.event_id = e.event_id
      AND e.user_id = p_user_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Hatırlatma bulunamadı veya bu kullanıcıya ait değil.';
    END IF;
END;
$$;

CREATE OR REPLACE PROCEDURE sp_delete_reminder(
    p_reminder_id  BIGINT,
    p_user_id      BIGINT
)
LANGUAGE plpgsql
AS $$
BEGIN
    DELETE FROM reminder r
    USING agenda_event e
    WHERE r.reminder_id = p_reminder_id
      AND r.event_id = e.event_id
      AND e.user_id = p_user_id;

    IF NOT FOUND THEN
        RAISE EXCEPTION 'Hatırlatma bulunamadı veya bu kullanıcıya ait değil.';
    END IF;
END;
$$;

-- ---------------------------------------------------------------------------
-- Rapor fonksiyonlari (SETOF / TABLE donduren fonksiyonlar)
-- ---------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION fn_get_agenda(
    p_user_id BIGINT,
    p_from    TIMESTAMPTZ,
    p_to      TIMESTAMPTZ
)
RETURNS TABLE (
    event_id        BIGINT,
    title           VARCHAR,
    description     TEXT,
    location        VARCHAR,
    starts_at       TIMESTAMPTZ,
    ends_at         TIMESTAMPTZ,
    status          VARCHAR,
    priority        SMALLINT,
    category_id     BIGINT,
    category_name   VARCHAR,
    category_color  VARCHAR,
    reminder_count  BIGINT
)
LANGUAGE sql
STABLE
AS $$
    SELECT e.event_id,
           e.title,
           e.description,
           e.location,
           e.starts_at,
           e.ends_at,
           e.status,
           e.priority,
           e.category_id,
           c.name,
           c.color,
           (SELECT count(*) FROM reminder r WHERE r.event_id = e.event_id)
    FROM agenda_event e
    LEFT JOIN category c ON c.category_id = e.category_id
    WHERE e.user_id = p_user_id
      AND e.starts_at >= p_from
      AND e.starts_at < p_to
    ORDER BY e.starts_at;
$$;

CREATE OR REPLACE FUNCTION fn_category_summary(
    p_user_id BIGINT,
    p_from    TIMESTAMPTZ,
    p_to      TIMESTAMPTZ
)
RETURNS TABLE (
    category_name   VARCHAR,
    category_color  VARCHAR,
    event_count     BIGINT,
    done_count      BIGINT,
    total_minutes   BIGINT
)
LANGUAGE sql
STABLE
AS $$
    SELECT COALESCE(c.name, 'Kategorisiz') AS category_name,
           COALESCE(c.color, '#94a3b8') AS category_color,
           count(*) AS event_count,
           count(*) FILTER (WHERE e.status = 'DONE') AS done_count,
           COALESCE(sum(EXTRACT(EPOCH FROM (e.ends_at - e.starts_at)) / 60)::bigint, 0) AS total_minutes
    FROM agenda_event e
    LEFT JOIN category c ON c.category_id = e.category_id
    WHERE e.user_id = p_user_id
      AND e.starts_at >= p_from
      AND e.starts_at < p_to
    GROUP BY c.name, c.color
    ORDER BY event_count DESC, category_name;
$$;

CREATE OR REPLACE FUNCTION fn_daily_event_counts(
    p_user_id BIGINT,
    p_from    TIMESTAMPTZ,
    p_to      TIMESTAMPTZ
)
RETURNS TABLE (
    day          DATE,
    event_count  BIGINT
)
LANGUAGE sql
STABLE
AS $$
    SELECT (e.starts_at AT TIME ZONE 'Europe/Istanbul')::date AS day,
           count(*) AS event_count
    FROM agenda_event e
    WHERE e.user_id = p_user_id
      AND e.starts_at >= p_from
      AND e.starts_at < p_to
    GROUP BY day
    ORDER BY day;
$$;

CREATE OR REPLACE FUNCTION fn_admin_user_summary()
RETURNS TABLE (
    user_id        BIGINT,
    username       VARCHAR,
    full_name      VARCHAR,
    role_name      VARCHAR,
    is_active      BOOLEAN,
    event_count    BIGINT,
    category_count BIGINT,
    last_event_at  TIMESTAMPTZ
)
LANGUAGE sql
STABLE
AS $$
    SELECT u.user_id,
           u.username,
           u.full_name,
           r.name,
           u.is_active,
           (SELECT count(*) FROM agenda_event e WHERE e.user_id = u.user_id),
           (SELECT count(*) FROM category c WHERE c.user_id = u.user_id),
           (SELECT max(e.starts_at) FROM agenda_event e WHERE e.user_id = u.user_id)
    FROM app_user u
    JOIN role r ON r.role_id = u.role_id
    ORDER BY u.user_id;
$$;

-- ZenZone - trigger fonksiyonlari ve trigger'lar

-- ---------------------------------------------------------------------------
-- updated_at otomatik guncelleme
-- ---------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION fn_set_updated_at()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    NEW.updated_at := now();
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_app_user_updated_at ON app_user;
CREATE TRIGGER trg_app_user_updated_at
    BEFORE UPDATE ON app_user
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

DROP TRIGGER IF EXISTS trg_category_updated_at ON category;
CREATE TRIGGER trg_category_updated_at
    BEFORE UPDATE ON category
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

DROP TRIGGER IF EXISTS trg_event_updated_at ON agenda_event;
CREATE TRIGGER trg_event_updated_at
    BEFORE UPDATE ON agenda_event
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

DROP TRIGGER IF EXISTS trg_reminder_updated_at ON reminder;
CREATE TRIGGER trg_reminder_updated_at
    BEFORE UPDATE ON reminder
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

DROP TRIGGER IF EXISTS trg_tag_updated_at ON tag;
CREATE TRIGGER trg_tag_updated_at
    BEFORE UPDATE ON tag
    FOR EACH ROW EXECUTE FUNCTION fn_set_updated_at();

-- ---------------------------------------------------------------------------
-- Genel amacli audit trigger
-- TG_ARGV[0] ilgili tablonun birincil anahtar kolonunun adidir.
-- app_user kayitlarinda password_hash audit kaydina yazilmaz.
-- ---------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION fn_audit_row()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_old JSONB;
    v_new JSONB;
    v_id  BIGINT;
BEGIN
    IF TG_OP = 'INSERT' THEN
        v_new := to_jsonb(NEW);
    ELSIF TG_OP = 'UPDATE' THEN
        v_old := to_jsonb(OLD);
        v_new := to_jsonb(NEW);
    ELSE
        v_old := to_jsonb(OLD);
    END IF;

    IF TG_TABLE_NAME = 'app_user' THEN
        IF v_old IS NOT NULL THEN
            v_old := v_old - 'password_hash';
        END IF;
        IF v_new IS NOT NULL THEN
            v_new := v_new - 'password_hash';
        END IF;
    END IF;

    v_id := COALESCE(
        (v_new ->> TG_ARGV[0])::bigint,
        (v_old ->> TG_ARGV[0])::bigint
    );

    INSERT INTO audit_log (table_name, operation, record_id, old_values, new_values)
    VALUES (TG_TABLE_NAME, left(TG_OP, 1), v_id, v_old, v_new);

    IF TG_OP = 'DELETE' THEN
        RETURN OLD;
    END IF;
    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_app_user_audit ON app_user;
CREATE TRIGGER trg_app_user_audit
    AFTER INSERT OR UPDATE OR DELETE ON app_user
    FOR EACH ROW EXECUTE FUNCTION fn_audit_row('user_id');

DROP TRIGGER IF EXISTS trg_category_audit ON category;
CREATE TRIGGER trg_category_audit
    AFTER INSERT OR UPDATE OR DELETE ON category
    FOR EACH ROW EXECUTE FUNCTION fn_audit_row('category_id');

DROP TRIGGER IF EXISTS trg_event_audit ON agenda_event;
CREATE TRIGGER trg_event_audit
    AFTER INSERT OR UPDATE OR DELETE ON agenda_event
    FOR EACH ROW EXECUTE FUNCTION fn_audit_row('event_id');

DROP TRIGGER IF EXISTS trg_reminder_audit ON reminder;
CREATE TRIGGER trg_reminder_audit
    AFTER INSERT OR UPDATE OR DELETE ON reminder
    FOR EACH ROW EXECUTE FUNCTION fn_audit_row('reminder_id');

DROP TRIGGER IF EXISTS trg_tag_audit ON tag;
CREATE TRIGGER trg_tag_audit
    AFTER INSERT OR UPDATE OR DELETE ON tag
    FOR EACH ROW EXECUTE FUNCTION fn_audit_row('tag_id');

-- ---------------------------------------------------------------------------
-- Ayni kullanici icin cakisan etkinlikleri engelle
-- Iptal edilen etkinlikler cakisma hesabina dahil edilmez.
-- ---------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION fn_prevent_event_overlap()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NEW.status = 'CANCELLED' THEN
        RETURN NEW;
    END IF;

    IF EXISTS (
        SELECT 1
        FROM agenda_event e
        WHERE e.user_id = NEW.user_id
          AND e.event_id <> NEW.event_id
          AND e.status <> 'CANCELLED'
          AND tstzrange(e.starts_at, e.ends_at, '[)')
              && tstzrange(NEW.starts_at, NEW.ends_at, '[)')
    ) THEN
        RAISE EXCEPTION 'Bu zaman aralığında başka bir etkinlik var.';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_event_no_overlap ON agenda_event;
CREATE TRIGGER trg_event_no_overlap
    BEFORE INSERT OR UPDATE ON agenda_event
    FOR EACH ROW EXECUTE FUNCTION fn_prevent_event_overlap();

-- ---------------------------------------------------------------------------
-- Hatirlatma zamani etkinlik baslangicindan sonra olamaz
-- ---------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION fn_validate_reminder()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
DECLARE
    v_starts_at TIMESTAMPTZ;
BEGIN
    SELECT e.starts_at INTO v_starts_at
    FROM agenda_event e
    WHERE e.event_id = NEW.event_id;

    IF v_starts_at IS NULL THEN
        RAISE EXCEPTION 'Etkinlik bulunamadı.';
    END IF;

    IF NEW.remind_at > v_starts_at THEN
        RAISE EXCEPTION 'Hatırlatma zamanı etkinlik başlangıcından sonra olamaz.';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_reminder_valid_time ON reminder;
CREATE TRIGGER trg_reminder_valid_time
    BEFORE INSERT OR UPDATE ON reminder
    FOR EACH ROW EXECUTE FUNCTION fn_validate_reminder();

-- ---------------------------------------------------------------------------
-- Etiketin, etkinligin sahibi olan kullaniciya ait olmasini saglar
-- ---------------------------------------------------------------------------

CREATE OR REPLACE FUNCTION fn_validate_event_tag()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NOT EXISTS (
        SELECT 1
        FROM agenda_event e
        JOIN tag t ON t.tag_id = NEW.tag_id
        WHERE e.event_id = NEW.event_id
          AND e.user_id = t.user_id
    ) THEN
        RAISE EXCEPTION 'Etiket bu etkinliğin kullanıcısına ait değil.';
    END IF;

    RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_event_tag_owner ON event_tag;
CREATE TRIGGER trg_event_tag_owner
    BEFORE INSERT OR UPDATE ON event_tag
    FOR EACH ROW EXECUTE FUNCTION fn_validate_event_tag();

-- ZenZone - ornek veriler
-- Demo hesaplari:
--   admin / admin123  (ADMIN)
--   demo  / demo123   (USER)
--   ayse  / ayse123   (USER)

INSERT INTO role (name, description) VALUES
    ('ADMIN', 'Sistem yöneticisi'),
    ('USER',  'Standart kullanici');

INSERT INTO app_user (username, email, password_hash, full_name, role_id, is_active)
VALUES
    ('admin', 'admin@zenzone.local', '$2b$10$w3evagwIha6S5xCmLDgvrOCskRWX..pLo3u48OpcFlitpuQhqfFja', 'Sistem Yöneticisi', (SELECT role_id FROM role WHERE name = 'ADMIN'), TRUE),
    ('demo',  'demo@zenzone.local',  '$2b$10$yGGZDCESL85xBUvsjuxVYOaCiqxvIZ7ZwuetKXIYTEbDP7FoTE9/a', 'Demo Kullanıcı',    (SELECT role_id FROM role WHERE name = 'USER'),  TRUE),
    ('ayse',  'ayse@zenzone.local',  '$2b$10$U5NEuoWjvteSTsTRIR0LyOnNATi0ZZfOWMxQRk6q4W74hHzJ1lpky', 'Ayşe Yılmaz',       (SELECT role_id FROM role WHERE name = 'USER'),  TRUE);

DO $$
DECLARE
    v_admin   BIGINT;
    v_demo    BIGINT;
    v_ayse    BIGINT;
    v_work    BIGINT;
    v_personal BIGINT;
    v_study   BIGINT;
    v_health  BIGINT;
    v_event   BIGINT;
    v_tag_project  BIGINT;
    v_tag_urgent   BIGINT;
    v_tag_study    BIGINT;
    v_tag_personal BIGINT;
    v_tag_team     BIGINT;
    v_today   DATE := (now() AT TIME ZONE 'Europe/Istanbul')::date;
BEGIN
    SELECT user_id INTO v_admin FROM app_user WHERE username = 'admin';
    SELECT user_id INTO v_demo  FROM app_user WHERE username = 'demo';
    SELECT user_id INTO v_ayse  FROM app_user WHERE username = 'ayse';

    INSERT INTO category (user_id, name, color, description)
    VALUES (v_demo, 'İş', '#2563eb', 'İş ve proje işleri')
    RETURNING category_id INTO v_work;

    INSERT INTO category (user_id, name, color, description)
    VALUES (v_demo, 'Kişisel', '#16a34a', 'Günlük kişisel işler')
    RETURNING category_id INTO v_personal;

    INSERT INTO category (user_id, name, color, description)
    VALUES (v_demo, 'Ders', '#d97706', 'Üniversite çalışmaları')
    RETURNING category_id INTO v_study;

    INSERT INTO category (user_id, name, color, description)
    VALUES (v_demo, 'Sağlık', '#dc2626', 'Sağlık randevuları')
    RETURNING category_id INTO v_health;

    INSERT INTO category (user_id, name, color, description)
    VALUES (v_ayse, 'İş', '#7c3aed', 'İş görevleri');

    INSERT INTO tag (user_id, name, color)
    VALUES (v_demo, 'Proje', '#2563eb')
    RETURNING tag_id INTO v_tag_project;

    INSERT INTO tag (user_id, name, color)
    VALUES (v_demo, 'Acil', '#dc2626')
    RETURNING tag_id INTO v_tag_urgent;

    INSERT INTO tag (user_id, name, color)
    VALUES (v_demo, 'Ders', '#d97706')
    RETURNING tag_id INTO v_tag_study;

    INSERT INTO tag (user_id, name, color)
    VALUES (v_demo, 'Kişisel', '#16a34a')
    RETURNING tag_id INTO v_tag_personal;

    INSERT INTO tag (user_id, name, color)
    VALUES (v_ayse, 'Ekip', '#7c3aed')
    RETURNING tag_id INTO v_tag_team;

    -- Demo kullanicisinin etkinlikleri
    INSERT INTO agenda_event (user_id, category_id, title, description, location, starts_at, ends_at, status, priority)
    VALUES (v_demo, v_work, 'Haftalık planlama', 'Haftanın hedeflerini belirle.', 'Ofis', (v_today + TIME '09:00') AT TIME ZONE 'Europe/Istanbul', (v_today + TIME '10:00') AT TIME ZONE 'Europe/Istanbul', 'PLANNED', 1)
    RETURNING event_id INTO v_event;

    INSERT INTO reminder (event_id, remind_at, message)
    VALUES (v_event, (v_today + TIME '08:30') AT TIME ZONE 'Europe/Istanbul', 'Haftalık planlama başlıyor');

    INSERT INTO agenda_event (user_id, category_id, title, description, location, starts_at, ends_at, status, priority)
    VALUES (v_demo, v_work, 'Proje toplantısı', 'Veritabanı projesinin ilerlemesini konuş.', 'Toplantı odası', (v_today + TIME '11:00') AT TIME ZONE 'Europe/Istanbul', (v_today + TIME '12:00') AT TIME ZONE 'Europe/Istanbul', 'PLANNED', 1);

    INSERT INTO agenda_event (user_id, category_id, title, description, location, starts_at, ends_at, status, priority)
    VALUES (v_demo, v_study, 'Veritabanı çalışması', 'Normalizasyon ve trigger konularını tekrar et.', 'Kütüphane', (v_today + TIME '14:00') AT TIME ZONE 'Europe/Istanbul', (v_today + TIME '15:30') AT TIME ZONE 'Europe/Istanbul', 'PLANNED', 2);

    INSERT INTO agenda_event (user_id, category_id, title, description, location, starts_at, ends_at, status, priority)
    VALUES (v_demo, v_personal, 'Spor', 'Haftalık spor programı.', 'Spor salonu', ((v_today + 1) + TIME '18:00') AT TIME ZONE 'Europe/Istanbul', ((v_today + 1) + TIME '19:00') AT TIME ZONE 'Europe/Istanbul', 'PLANNED', 3)
    RETURNING event_id INTO v_event;

    INSERT INTO reminder (event_id, remind_at, message)
    VALUES (v_event, ((v_today + 1) + TIME '17:00') AT TIME ZONE 'Europe/Istanbul', 'Spor için hazırlan');

    INSERT INTO agenda_event (user_id, category_id, title, description, location, starts_at, ends_at, status, priority)
    VALUES (v_demo, v_health, 'Doktor kontrolü', 'Yıllık kontrol randevusu.', 'Sağlık merkezi', ((v_today + 2) + TIME '08:30') AT TIME ZONE 'Europe/Istanbul', ((v_today + 2) + TIME '09:15') AT TIME ZONE 'Europe/Istanbul', 'PLANNED', 1)
    RETURNING event_id INTO v_event;

    INSERT INTO reminder (event_id, remind_at, message)
    VALUES (v_event, ((v_today + 2) + TIME '08:00') AT TIME ZONE 'Europe/Istanbul', 'Doktor randevusu');

    INSERT INTO agenda_event (user_id, category_id, title, description, location, starts_at, ends_at, status, priority)
    VALUES (v_demo, v_work, 'Sunum hazırlığı', 'Proje sunumunu hazırla.', 'Ev', ((v_today + 5) + TIME '10:00') AT TIME ZONE 'Europe/Istanbul', ((v_today + 5) + TIME '11:00') AT TIME ZONE 'Europe/Istanbul', 'PLANNED', 2);

    INSERT INTO agenda_event (user_id, category_id, title, description, location, starts_at, ends_at, status, priority)
    VALUES (v_demo, v_personal, 'Alışveriş', 'Haftalık market alışverişi.', 'Market', ((v_today - 1) + TIME '16:00') AT TIME ZONE 'Europe/Istanbul', ((v_today - 1) + TIME '17:00') AT TIME ZONE 'Europe/Istanbul', 'DONE', 3);

    -- Admin etkinligi
    INSERT INTO agenda_event (user_id, category_id, title, description, location, starts_at, ends_at, status, priority)
    VALUES (v_admin, NULL, 'Kullanıcı kontrolü', 'Yeni kullanıcıları ve audit kayıtlarını gözden geçir.', 'Ofis', (v_today + TIME '15:00') AT TIME ZONE 'Europe/Istanbul', (v_today + TIME '16:00') AT TIME ZONE 'Europe/Istanbul', 'PLANNED', 2);

    -- Ayse'nin etkinligi
    INSERT INTO agenda_event (user_id, category_id, title, description, location, starts_at, ends_at, status, priority)
    VALUES (v_ayse, (SELECT category_id FROM category WHERE user_id = v_ayse AND name = 'İş'), 'Ekip senkronizasyonu', 'Haftalık ekip toplantısı.', 'Ofis', (v_today + TIME '10:00') AT TIME ZONE 'Europe/Istanbul', (v_today + TIME '11:00') AT TIME ZONE 'Europe/Istanbul', 'PLANNED', 2);

    -- Etiket atamalari
    INSERT INTO event_tag (event_id, tag_id)
    SELECT e.event_id, v_tag_project FROM agenda_event e
    WHERE e.user_id = v_demo AND e.title = 'Haftalık planlama';

    INSERT INTO event_tag (event_id, tag_id)
    SELECT e.event_id, v_tag_project FROM agenda_event e
    WHERE e.user_id = v_demo AND e.title = 'Proje toplantısı';

    INSERT INTO event_tag (event_id, tag_id)
    SELECT e.event_id, v_tag_urgent FROM agenda_event e
    WHERE e.user_id = v_demo AND e.title = 'Proje toplantısı';

    INSERT INTO event_tag (event_id, tag_id)
    SELECT e.event_id, v_tag_study FROM agenda_event e
    WHERE e.user_id = v_demo AND e.title = 'Veritabanı çalışması';

    INSERT INTO event_tag (event_id, tag_id)
    SELECT e.event_id, v_tag_personal FROM agenda_event e
    WHERE e.user_id = v_demo AND e.title = 'Spor';

    INSERT INTO event_tag (event_id, tag_id)
    SELECT e.event_id, v_tag_urgent FROM agenda_event e
    WHERE e.user_id = v_demo AND e.title = 'Doktor kontrolü';

    INSERT INTO event_tag (event_id, tag_id)
    SELECT e.event_id, v_tag_project FROM agenda_event e
    WHERE e.user_id = v_demo AND e.title = 'Sunum hazırlığı';

    INSERT INTO event_tag (event_id, tag_id)
    SELECT e.event_id, v_tag_study FROM agenda_event e
    WHERE e.user_id = v_demo AND e.title = 'Sunum hazırlığı';

    INSERT INTO event_tag (event_id, tag_id)
    SELECT e.event_id, v_tag_personal FROM agenda_event e
    WHERE e.user_id = v_demo AND e.title = 'Alışveriş';

    INSERT INTO event_tag (event_id, tag_id)
    SELECT e.event_id, v_tag_team FROM agenda_event e
    WHERE e.user_id = v_ayse AND e.title = 'Ekip senkronizasyonu';
END;
$$;

COMMIT;
