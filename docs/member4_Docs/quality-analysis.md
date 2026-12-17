# Quality analysis: performance, availability, modifiability

**Author:** Youssef (Member 4). **Scope:** our architecture choice (layered modular monolith,
ADR-001) with event-driven Notifications and Reconciliation through RabbitMQ (ADR-002),
deployed with Docker Compose on one laptop.

## Performance (target: 100 payments per second for 1 minute against the mock billers)

What helps:
- One process, one database: modules call each other in memory, with no network hop between them.
- Sending SMS/push and reconciling settlement files are **off the payment path**: the payment
  only publishes a small event after commit (ADR-002), so slow providers do not slow payments.
- Wallet holds use row locks on one wallet only, so payments of different customers do not wait
  for each other. Indexes exist on the columns we search (`payments` reference and idempotency
  key, `notifications.status`, `reconciliation_items.settlement_file_id`).

What limits it:
- Each payment does several database writes (payment, events, ledger entries, hold) inside one
  transaction; PostgreSQL on a laptop is the main bottleneck.
- The mock billers run inside the same app (ElectroCo answers quickly, AquaCo waits 2-4 s), so
  under load they share the app's threads and CPU with the real code.
- Fraud checks (Member 2) limit how many payments one customer can make, so a load test must use
  many customers, not one.

**Measured result** (k6, team laptop, 60 s per run, details in `load-test.md`):

| Rate asked | Completed | Completed rate | p95 payment time |
| --- | --- | --- | --- |
| 100/s (run 2) | about 3.3/s | 51.7% of started (5,229 could not start) | 60 s (timeouts) |
| 20/s (run 3) | 20/s | 100% | 575 ms |

The target of 100 payments per second is **not met**; the laptop sustains at least 20/s.
Main causes (found in run 1): a BCrypt password check on every request (HTTP Basic, stateless),
database connections held during the biller call (open-session-in-view; we raised the pool
from 10 to 30, which helped but was not enough), and the mock billers sharing the app's threads.
What a real system would change: log in once and use a session or token instead of HTTP Basic on
every call; turn off open-session-in-view and keep transactions short; run the mock billers in
their own container; measure again.

## Availability

- Health check: `/actuator/health` covers the app, PostgreSQL and (in Docker) RabbitMQ. The CD
  pipeline deploys only if it says `UP` within 3 minutes, otherwise it **rolls back** to the
  previous image (`docs/member4_Docs/deployment-and-rollback.md`).
- A biller outage does not stop other billers: each biller has its own adapter and timeout;
  a timeout makes the payment Unknown (money stays held) and the retry job asks again later.
- A notification provider outage does not stop payments (hard case 5): messages stay `PENDING`,
  are retried every minute, and become `UNDELIVERED` after the first try and 3 retries.
- RabbitMQ keeps messages while Notifications or Reconciliation is busy; failures go to
  dead-letter queues instead of disappearing.
- Weak points (accepted for a student project): everything runs on **one laptop** (single point
  of failure, no replicas); the database has no backup schedule; an event is lost if RabbitMQ is
  down exactly when a payment commits (no outbox, see ADR-002).

## Modifiability

- **New biller** (target: touches only Biller Integration and configuration): a new adapter
  class plus catalog rows / settings (Adapter + Factory, Member 3). Proven by the ElectroCo v2
  change request, which changed only `com.paylink.billers` files.
- **New notification channel** (for example EMAIL): add one `MessageSender` implementation; the
  `NotificationService`, the templates and Payments do not change.
- **New reaction to payments** (for example FR-28 daily totals): add one more queue bound to
  `payment.#`; Payments does not change (Observer, see the pattern note).
- **New reconciliation rule**: one place, the pure `ReconciliationRules` class, with its own tests.
- Each module owns its tables and migration range (V1-V9 Member 1, V10-V19 Member 2,
  V20-V29 Member 3, V30+ Member 4), so changes in one module rarely break another.
- Cost of these choices: more classes and indirection (ports, adapters, events) than a simple
  CRUD app, and two event transports (`direct` and `rabbit`) to keep working.
