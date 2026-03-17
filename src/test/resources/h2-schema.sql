DROP TABLE IF EXISTS fraud_alerts;
DROP TABLE IF EXISTS transactions;

CREATE TABLE transactions (
    id UUID NOT NULL DEFAULT RANDOM_UUID(),
    reference VARCHAR(64) NOT NULL UNIQUE,
    customer_id VARCHAR(64) NOT NULL,
    account_number VARCHAR(32) NOT NULL,
    amount DECIMAL(19, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL DEFAULT 'ZAR',
    merchant_id VARCHAR(64),
    merchant_name VARCHAR(255),
    merchant_category VARCHAR(64),
    transaction_type VARCHAR(50) NOT NULL,
    channel VARCHAR(50) NOT NULL,
    country_code VARCHAR(3),
    ip_address VARCHAR(45),
    status VARCHAR(50) NOT NULL DEFAULT 'PENDING',
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (id)
);

CREATE TABLE fraud_alerts (
    id UUID NOT NULL DEFAULT RANDOM_UUID(),
    transaction_id UUID NOT NULL,
    risk_score INTEGER NOT NULL,
    risk_level VARCHAR(50) NOT NULL,
    triggered_rules VARCHAR ARRAY,
    reasons VARCHAR ARRAY,
    status VARCHAR(50) NOT NULL DEFAULT 'OPEN',
    notes TEXT,
    resolved_by VARCHAR(255),
    resolved_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
    PRIMARY KEY (id),
    FOREIGN KEY (transaction_id) REFERENCES transactions (id)
);
