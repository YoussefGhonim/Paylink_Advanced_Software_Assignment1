# ADR-002: How the modules communicate

- **Status:** Accepted (Phase 2)
- **Date:** 13 December 2026
- **Author:** Youssef (Member 4)
- **Related:** `docs/architecture.md` section 5 (Phase 1 plan), ADR-001 (architecture style), ADR-003 (data ownership)

## Context

PayLink is a layered modular monolith (ADR-001). The modules (Accounts, Payments, Billers,
Notifications, Reconciliation) must work together:

- Payments must tell the customer about every final result (FR-22), but a notification problem
  must **never** change a payment (brief 3.3; hard case 5: "the SMS provider is down").
- Reconciliation reads a whole settlement file and compares hundreds of payments (FR-26). This
  should not slow down the upload request or the payment flow.
- Payments, Billers and Accounts need an answer straight away (hold money, call the biller,
  settle the wallet) and must stay in one database transaction.

Phase 1 decided: modules start with direct calls, then **Notifications and Reconciliation move to
events through RabbitMQ**. This ADR records that decision with the options we compared.

## Options

### Option A: direct method calls through ports (everything synchronous)
Payments calls `PaymentNotifier.notifyCustomer(payment)`, and the notifier sends the SMS at once.

- + Simplest; easy to debug and to test; no extra container.
- + One stack trace for the whole flow.
- − The payment request waits for the SMS and push providers. A slow provider makes paying slow.
- − A notification error inside the payment transaction can roll the payment back (we saw this
  risk ourselves, see the Member 4 prompt log, 13 Dec, Step 2).
- − Notifications cannot be scaled or restarted on their own.

### Option B: in-process Spring events (`ApplicationEventPublisher` + `@TransactionalEventListener`)
- + No broker; events are delivered after commit inside the same JVM.
- + Decouples the code like Option C.
- − Events live only in memory: if the app stops between the commit and the listener, the event
  is lost, and there is no retry or dead-letter queue.
- − Does not meet the brief's requirement to evolve "through a message broker or event bus ...
  running in docker compose" in a way we can show and inspect.

### Option C: events through RabbitMQ (chosen for Notifications and Reconciliation)
- Payments' port `PaymentNotifier` is implemented by `PaymentEventNotifier` (`@Primary`). After
  the payment's transaction commits, it publishes a `PaymentMessage` to the topic exchange
  `paylink.events` with the key `payment.<status>` (for example `payment.completed`).
- The queue `paylink.notifications.payment-events` delivers it to `PaymentEventListener`, which
  calls `NotificationService` (SMS + push, retries, undelivered).
- An uploaded settlement file is published as `settlement.received` to the queue
  `paylink.reconciliation.settlement-files`; `SettlementFileListener` reconciles it.
- Both queues are durable and have a dead-letter queue (`*.dlq`) for messages that fail.

- + The payment request only publishes a small message; sending SMS, push and comparing files
  happen later, in another thread, so payment speed does not depend on providers.
- + A provider outage or a Notifications bug cannot change a payment (hard case 5).
- + RabbitMQ keeps messages while Notifications is busy or restarting; failed messages are kept
  in the dead-letter queue instead of being lost silently.
- + New observers can subscribe to `payment.#` without changing Payments (for example FR-28
  daily totals).
- − One more container to run and monitor (RabbitMQ in `docker-compose.yml`).
- − Eventual consistency: the SMS arrives a little after the payment completes.
- − Messages can arrive twice, so consumers must be idempotent (we store one notification per
  payment, template and channel, and skip a settlement file that was already reconciled).
- − If the broker is down at the exact moment a payment commits, that event is lost (logged).
  The full fix is a transactional outbox table; we decided it is more than this project needs.

## Decision

- **Payments, Billers and Accounts keep synchronous calls through ports** (Option A), because
  holding, sending and settling money must be immediate and in one transaction.
- **Notifications and Reconciliation use events through RabbitMQ** (Option C), as planned in Phase 1.
- For unit tests and for running without Docker, a setting switches the event transport to a
  direct method call: `paylink.events.mode=direct` (default) or `rabbit` (docker compose).
  The modules do not know which one is used; only the publisher adapter changes.

## Consequences

- `docker-compose.yml` runs `rabbitmq:4-management`; the app waits for its health check.
- CI does not need a broker: all tests run in `direct` mode.
- Reconciliation changes Unknown payments only through Member 3's transactional `PaymentUpdates`
  port, never by calling `PaymentService.handleBillerResult` directly from a listener.
- Known limit, accepted: an event can be lost if RabbitMQ is down at commit time (no outbox).
