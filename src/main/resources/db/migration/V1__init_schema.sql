-- Fraud Rule Engine Database Schema

CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- Enum types
CREATE TYPE transaction_type AS ENUM ('DEBIT', 'CREDIT', 'TRANSFER', 'REVERSAL');
CREATE TYPE transaction_channel AS ENUM ('POS', 'ONLINE', 'ATM', 'MOBILE', 'BRANCH');
CREATE TYPE transaction_status AS ENUM ('PENDING', 'PROCESSED', 'FLAGGED', 'REVERSED');
CREATE TYPE risk_level AS ENUM ('LOW', 'MEDIUM', 'HIGH', 'CRITICAL');
CREATE TYPE alert_status AS ENUM ('OPEN', 'INVESTIGATING', 'RESOLVED', 'FALSE_POSITIVE');

-- Transactions table
CREATE TABLE transactions (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    reference       VARCHAR(64)  NOT NULL UNIQUE,
    customer_id     VARCHAR(64)  NOT NULL,
    account_number  VARCHAR(32)  NOT NULL,
    amount          NUMERIC(19,2) NOT NULL,
    currency        VARCHAR(3)   NOT NULL DEFAULT 'ZAR',
    merchant_id     VARCHAR(64),
    merchant_name   VARCHAR(255),
    merchant_category VARCHAR(64),
    transaction_type  transaction_type NOT NULL,
    channel           transaction_channel NOT NULL,
    country_code      VARCHAR(3),
    ip_address        VARCHAR(45),
    status            transaction_status NOT NULL DEFAULT 'PENDING',
    timestamp         TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_transactions_customer_id     ON transactions(customer_id);
CREATE INDEX idx_transactions_timestamp       ON transactions(timestamp DESC);
CREATE INDEX idx_transactions_status          ON transactions(status);
CREATE INDEX idx_transactions_customer_time   ON transactions(customer_id, timestamp DESC);
CREATE INDEX idx_transactions_merchant        ON transactions(merchant_id);

-- Fraud alerts table
CREATE TABLE fraud_alerts (
    id              UUID PRIMARY KEY DEFAULT uuid_generate_v4(),
    transaction_id  UUID         NOT NULL REFERENCES transactions(id),
    risk_score      INT          NOT NULL,
    risk_level      risk_level   NOT NULL,
    triggered_rules TEXT[]       NOT NULL DEFAULT '{}',
    reasons         TEXT[]       NOT NULL DEFAULT '{}',
    status          alert_status NOT NULL DEFAULT 'OPEN',
    notes           TEXT,
    resolved_by     VARCHAR(255),
    resolved_at     TIMESTAMP WITH TIME ZONE,
    created_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_fraud_alerts_transaction_id ON fraud_alerts(transaction_id);
CREATE INDEX idx_fraud_alerts_status         ON fraud_alerts(status);
CREATE INDEX idx_fraud_alerts_risk_level     ON fraud_alerts(risk_level);
CREATE INDEX idx_fraud_alerts_created_at     ON fraud_alerts(created_at DESC);

-- Auto-update updated_at trigger
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_transactions_updated_at
    BEFORE UPDATE ON transactions
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_fraud_alerts_updated_at
    BEFORE UPDATE ON fraud_alerts
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();
