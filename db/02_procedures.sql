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
