CREATE TABLE orders (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL,
    total_amount NUMERIC(14, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    ordered_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(20) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT fk_orders_customer FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE RESTRICT,
    CONSTRAINT ck_orders_amount CHECK (total_amount >= 0.01),
    CONSTRAINT ck_orders_currency CHECK (currency IN ('PLN', 'EUR', 'TRY')),
    CONSTRAINT ck_orders_status CHECK (status IN ('PLACED', 'COMPLETED', 'CANCELLED', 'REFUNDED'))
);

CREATE INDEX ix_orders_ordered_at_id ON orders (ordered_at, id);
CREATE INDEX ix_orders_customer_ordered_at_id ON orders (customer_id, ordered_at, id);
