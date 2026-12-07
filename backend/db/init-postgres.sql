-- One PostgreSQL server, one database per service (database-per-service pattern).
-- Run once:  psql -U postgres -f backend/db/init-postgres.sql
CREATE USER munchly WITH PASSWORD 'munchly123';
CREATE DATABASE userdb    OWNER munchly;
CREATE DATABASE orderdb   OWNER munchly;
CREATE DATABASE paymentdb OWNER munchly;
