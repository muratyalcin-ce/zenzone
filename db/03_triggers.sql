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
