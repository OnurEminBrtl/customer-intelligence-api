-- Synthetic NovaShop fixture, referenceDate=2026-06-30. Never run on real customer data.
-- Refuses non-empty tables and commits the whole fixture atomically.
BEGIN;
LOCK TABLE customers, orders IN EXCLUSIVE MODE;
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM customers) OR EXISTS (SELECT 1 FROM orders) THEN
        RAISE EXCEPTION 'Demo seed requires empty customer/order tables; no rows were changed.';
    END IF;
END;
$$;

INSERT INTO customers(id,first_name,last_name,email,created_at,updated_at) VALUES
('00000000-0000-0000-0000-000000000001','Demo','VIP','demo-vip@example.test','2026-01-01T00:00:00Z','2026-01-01T00:00:00Z'),
('00000000-0000-0000-0000-000000000002','Demo','Loyal','demo-loyal@example.test','2026-01-01T00:00:00Z','2026-01-01T00:00:00Z'),
('00000000-0000-0000-0000-000000000003','Demo','New','demo-new@example.test','2026-06-28T00:00:00Z','2026-06-28T00:00:00Z'),
('00000000-0000-0000-0000-000000000004','Demo','AtRisk','demo-risk@example.test','2026-01-01T00:00:00Z','2026-01-01T00:00:00Z'),
('00000000-0000-0000-0000-000000000005','Demo','Inactive','demo-inactive@example.test','2026-01-01T00:00:00Z','2026-01-01T00:00:00Z'),
('00000000-0000-0000-0000-000000000006','Demo','NoPurchases','demo-none@example.test','2026-06-29T00:00:00Z','2026-06-29T00:00:00Z');

WITH fixture(n,customer_no,amount,currency,ordered_at,status) AS (VALUES
(1,1,200.00,'PLN','2026-06-29T12:00:00Z','COMPLETED'),
(2,1,200.00,'PLN','2026-06-29T12:00:00Z','COMPLETED'),
(3,1,200.00,'PLN','2026-06-29T12:00:00Z','COMPLETED'),
(4,1,200.00,'PLN','2026-06-29T12:00:00Z','COMPLETED'),
(5,1,200.00,'PLN','2026-06-29T12:00:00Z','COMPLETED'),
(6,2,50.00,'PLN','2026-06-20T12:00:00Z','COMPLETED'),
(7,2,50.00,'PLN','2026-06-20T12:00:00Z','COMPLETED'),
(8,3,25.00,'PLN','2026-06-28T12:00:00Z','COMPLETED'),
(9,4,100.00,'PLN','2026-05-16T12:00:00Z','COMPLETED'),
(10,4,100.00,'PLN','2026-05-16T12:00:00Z','COMPLETED'),
(11,4,100.00,'PLN','2026-05-16T12:00:00Z','COMPLETED'),
(12,5,10.00,'PLN','2026-02-01T12:00:00Z','COMPLETED'),
(13,1,500.00,'EUR','2026-06-29T12:00:00Z','COMPLETED'),
(14,3,999.00,'PLN','2026-06-29T12:00:00Z','PLACED'),
(15,4,999.00,'PLN','2026-06-29T12:00:00Z','REFUNDED'),
(16,5,999.00,'PLN','2026-06-29T12:00:00Z','CANCELLED'))
INSERT INTO orders(id,customer_id,total_amount,currency,ordered_at,status,created_at,updated_at)
SELECT ('10000000-0000-0000-0000-' || lpad(n::text,12,'0'))::uuid,
       ('00000000-0000-0000-0000-' || lpad(customer_no::text,12,'0'))::uuid,
       amount,currency,ordered_at::timestamptz,status,ordered_at::timestamptz,ordered_at::timestamptz
FROM fixture;
COMMIT;
