CREATE TABLE customers (
    id UUID PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_customers_first_name CHECK (length(btrim(first_name)) > 0),
    CONSTRAINT ck_customers_last_name CHECK (length(btrim(last_name)) > 0),
    CONSTRAINT ck_customers_email CHECK (length(btrim(email)) > 0)
);

CREATE UNIQUE INDEX uk_customers_email ON customers (lower(email));
CREATE INDEX ix_customers_created_at_id ON customers (created_at, id);
