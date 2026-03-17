-- Replace PostgreSQL custom enum types with VARCHAR so Hibernate's
-- @Enumerated(EnumType.STRING) can insert values without explicit casts.

ALTER TABLE transactions
    ALTER COLUMN transaction_type  TYPE VARCHAR(16) USING transaction_type::text,
    ALTER COLUMN channel           TYPE VARCHAR(16) USING channel::text,
    ALTER COLUMN status            TYPE VARCHAR(16) USING status::text;

ALTER TABLE fraud_alerts
    ALTER COLUMN risk_level TYPE VARCHAR(16) USING risk_level::text,
    ALTER COLUMN status     TYPE VARCHAR(16) USING status::text;

DROP TYPE transaction_type    CASCADE;
DROP TYPE transaction_channel CASCADE;
DROP TYPE transaction_status  CASCADE;
DROP TYPE risk_level          CASCADE;
DROP TYPE alert_status        CASCADE;
