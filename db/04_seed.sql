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
