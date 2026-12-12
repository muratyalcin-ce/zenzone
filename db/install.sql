\encoding UTF8
\set ON_ERROR_STOP on

\ir 00_reset.sql
\ir 01_schema.sql
\ir 02_procedures.sql
\ir 03_triggers.sql
\ir 04_seed.sql

\echo 'ZenZone veritabani basariyla kuruldu.'
\echo 'Demo hesaplari: admin/admin123, demo/demo123, ayse/ayse123'
