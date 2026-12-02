CREATE TABLE campaigns (
    id UUID PRIMARY KEY,
    name VARCHAR(120) NOT NULL CHECK (length(trim(name)) > 0),
    objective VARCHAR(1000) NOT NULL CHECK (length(trim(objective)) > 0),
    segment VARCHAR(20) NOT NULL CHECK (segment IN ('VIP','LOYAL','NEW','AT_RISK','INACTIVE')),
    channel VARCHAR(20) NOT NULL CHECK (channel IN ('EMAIL','SMS','SOCIAL')),
    budget NUMERIC(14,2) NOT NULL CHECK (budget >= 0),
    currency VARCHAR(3) NOT NULL CHECK (currency IN ('PLN','EUR','TRY')),
    start_date DATE NOT NULL,
    end_date DATE NOT NULL CHECK (end_date >= start_date),
    reference_date DATE NOT NULL,
    lookback_days INTEGER NOT NULL CHECK (lookback_days BETWEEN 1 AND 3660),
    status VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT','ACTIVE','COMPLETED','CANCELLED')),
    audience_count_at_activation BIGINT CHECK (audience_count_at_activation > 0),
    activated_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT ck_campaign_activation CHECK (
        (audience_count_at_activation IS NULL AND activated_at IS NULL AND status IN ('DRAFT','CANCELLED')) OR
        (audience_count_at_activation IS NOT NULL AND activated_at IS NOT NULL AND status IN ('ACTIVE','COMPLETED','CANCELLED')))
);
CREATE INDEX ix_campaigns_created_id ON campaigns (created_at DESC,id DESC);
CREATE TABLE campaign_results (
    id UUID PRIMARY KEY,
    campaign_id UUID NOT NULL REFERENCES campaigns(id) ON DELETE RESTRICT,
    variant VARCHAR(1) NOT NULL CHECK (variant IN ('A','B')),
    exposed BIGINT NOT NULL CHECK (exposed BETWEEN 0 AND 1000000000),
    conversions BIGINT NOT NULL CHECK (conversions BETWEEN 0 AND exposed),
    new_customers BIGINT NOT NULL CHECK (new_customers BETWEEN 0 AND conversions),
    spend NUMERIC(14,2) NOT NULL CHECK (spend >= 0),
    revenue NUMERIC(14,2) NOT NULL CHECK (revenue >= 0),
    CONSTRAINT uq_campaign_result UNIQUE (campaign_id,variant),
    CONSTRAINT ck_result_empty CHECK (exposed > 0 OR (spend=0 AND revenue=0)),
    CONSTRAINT ck_result_revenue CHECK (conversions > 0 OR revenue=0)
);
