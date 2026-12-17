-- Test data only (loaded by the integration profile, never in production).
-- Member 2's database tests use services 9001 and 9002. Since V20 the
-- payments and fee_rules tables need those services to really exist.

INSERT INTO billers (id, code, name, category, protocol)
VALUES (9000, 'TESTBILLER', 'Test biller', 'ELECTRICITY', 'REST_JSON')
ON CONFLICT (id) DO NOTHING;

INSERT INTO biller_services (id, biller_id, name, min_amount, max_amount) VALUES
    (9001, 9000, 'Test service for payment flows', 1.00, 100000.00),
    (9002, 9000, 'Test service for fee rules', 1.00, 100000.00)
ON CONFLICT (id) DO NOTHING;
