# Messages from Member 3 (Menna) — branch `feature/billers`

## For Member 1 — please run my database tests (I have no Docker)

```
git fetch origin
git checkout feature/billers
git pull
$env:PAYLINK_TEST_DB_URL = "jdbc:postgresql://localhost:5432/paylink_test"
$env:PAYLINK_TEST_DB_USERNAME = "paylink_test"
$env:PAYLINK_TEST_DB_PASSWORD = "<your test password>"
.\mvnw.cmd clean test "-Dtest=*IT"
```

Please send me the `Tests run:` lines of `BillerCatalogPersistenceIT` and `PaymentFlowIT`.
Note: the integration profile now also loads `src/test/resources/db/testdata`
(test services 9001 and 9002 used by Member 2's tests), because V20 adds foreign keys
from `payments` and `fee_rules` to `biller_services`.

## For Sandra (Member 2)

1. Done as you asked: `fk_payments_service` and `fk_fee_rules_service` (V20), seed fee
   rules (electricity and water FIXED 2.50, mobile 1.5% with 1.00 minimum),
   `DatabaseBillerCatalog` and `BillerIntegrationGateway` as `@Primary`.
2. I changed your `PaymentFlowIT` as its comment said: the test catalog and test gateway
   beans are replaced by one test adapter for `TESTBILLER` (service 9001).
3. **Bug found on a real database:** `PaymentService.handleBillerResult` has no
   `@Transactional`. Called outside a web request (scheduled jobs), `payment.complete()`
   throws `LazyInitializationException` on `events` after the wallet was settled, so the
   money is taken but the payment stays UNKNOWN. Please add `@Transactional` to that
   method. My callbacks and retries already open a transaction, so they are safe.
4. Please open the PR `feature/payments` → `develop`; I will open mine after it.

## For Member 4

1. Scheduling is switched on (`@EnableScheduling` in `BillerIntegrationConfiguration`).
2. For reconciliation results, call `com.paylink.billers.application.PaymentUpdates.billerAnswered`
   (it runs in a transaction) instead of `PaymentService.handleBillerResult` directly.
3. Payments still Unknown after 3 retries are logged as "left for reconciliation".
4. CI: my `*IT` tests need PostgreSQL in the pipeline like Member 2's.

## Settings I added (all have defaults)

| Setting | Default |
| --- | --- |
| `paylink.billers.timeout` | `PT10S` |
| `paylink.billers.retry.waits` | `PT1M,PT5M,PT15M` |
| `paylink.billers.electroco.version` | `v2` |
| `paylink.billers.electroco.signing-secret` / `paylink.billers.topupnet.callback-secret` | demo secrets (set real ones outside development) |
| `paylink.mock-billers.enabled` | `true` |
| `paylink.mock-billers.topupnet.callback-delay` | `PT30S` |
