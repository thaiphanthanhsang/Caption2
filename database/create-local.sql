-- psql ONLY, for native PostgreSQL. Run as postgres against database postgres:
-- psql -U postgres -d postgres -v demo_password=officehours_dev -f database/create-local.sql
-- Choose another demo_password if desired and use the same value in backend/.env.
\set ON_ERROR_STOP on
\if :{?demo_password}
\else
  \echo 'Missing -v demo_password=YOUR_LOCAL_PASSWORD'
  \quit 1
\endif
SELECT format('CREATE ROLE officehours LOGIN PASSWORD %L', :'demo_password')
WHERE NOT EXISTS(SELECT 1 FROM pg_roles WHERE rolname='officehours')
\gexec
SELECT 'CREATE DATABASE officehours_demo OWNER officehours'
WHERE NOT EXISTS(SELECT 1 FROM pg_database WHERE datname='officehours_demo')
\gexec
\connect officehours_demo
-- Extensions need elevated privileges on some PostgreSQL installations.
CREATE EXTENSION IF NOT EXISTS citext;
CREATE EXTENSION IF NOT EXISTS btree_gist;
\echo 'Database ready. Existing role passwords are never reset. Start backend to run Flyway next.'
