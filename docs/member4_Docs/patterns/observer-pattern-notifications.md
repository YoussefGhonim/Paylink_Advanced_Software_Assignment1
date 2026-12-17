# Design pattern note: Observer (payment notifications)

**Author:** Youssef (Member 4 - Notifications, Reconciliation, DevOps)
**Requirements:** FR-22 (SMS and push on completion and failure), FR-23 (3 retries, then
undelivered), hard cases 2, 3 and 5
**Code:** `com.paylink.notifications` - `PaymentEventNotifier` (subject side, adapter of Member 2's
`PaymentNotifier` port), `PaymentEventPublisher` with `DirectPaymentEventPublisher` /
`RabbitPaymentEventPublisher`, `PaymentEventListener` (observer), `NotificationService`
**Commits:** red `203410e` -> green `8050e15` -> refactor `4b0791e` (notifications core);
red `2531a60` -> green `ea3370d` -> refactor `30d3705` (Observer through RabbitMQ)

## 1. The problem

When a payment reaches a result (Completed, Failed, Unknown, Refunded, Rejected), several things
may need to happen: send an SMS, send a push message, and later maybe count daily totals (FR-28).
Payments (Member 2) should not know about any of them:
- a slow or broken SMS provider must not slow down or change a payment (hard case 5);
- adding a new reaction must not mean editing `PaymentService`.

Member 2 already gave us a port: `PaymentNotifier.notifyCustomer(Payment)`, with a placeholder
`LoggingPaymentNotifier`.

## 2. Code before (illustration, not committed)

```java
// inside PaymentService, after the payment completes
smsProvider.send(customerPhone, "Your payment " + payment.getReference() + " was completed");
pushProvider.send(customerId, "Payment completed");
// if the SMS provider throws, the payment transaction fails too
```

## 3. AI prompt and answer

Prompt (from my handover prompt, section 8, sent with "Ok proceed" for Step 2):
> "Follow the Observer pattern for notifications. [...] The existing `PaymentNotifier` adapter
> publishes an event. RabbitMQ delivers the event. A Notifications listener consumes it."

Answer (summary): a `@Primary` `PaymentEventNotifier` that turns the `Payment` into a small
`PaymentMessage` and publishes it; a `RabbitPaymentEventPublisher` (topic exchange
`paylink.events`, key `payment.<status>`) and a `DirectPaymentEventPublisher` for tests; a
`PaymentEventListener` on the queue that calls `NotificationService`; a dead-letter queue.

## 4. My critique of the AI answer

| What | Problem | What we did |
| --- | --- | --- |
| Where the event is sent | The first version would send while the payment's transaction was still open; a listener could see a payment that is later rolled back, and a database error in Notifications could roll the payment back | Publish only **after commit** (`TransactionSynchronization.afterCommit`) and run `notifyPayment` in its own transaction (`REQUIRES_NEW`) |
| Lost events | If RabbitMQ is down at that moment, the event is lost (only logged) | Accepted and written in ADR-002; the real fix (outbox table) is more than we need |
| Library name | The AI used `spring-boot-starter-amqp`, which in Spring Boot 4.2 is generic AMQP 1.0, not RabbitMQ; the build failed | Changed to `spring-boot-starter-rabbitmq` |
| Duplicates | RabbitMQ can deliver a message twice | One notification per payment + template + channel (check + UNIQUE constraint in V30) |
| Over-engineering risk | A full event bus with many event types was not needed | One event type (`PaymentMessage`), one exchange, one queue per module |

## 5. Final code (short)

```java
@Primary
@Component
public class PaymentEventNotifier implements PaymentNotifier {      // what Payments calls

    private final PaymentEventPublisher publisher;                    // direct or RabbitMQ

    @Override
    public void notifyCustomer(Payment payment) {
        PaymentMessage message = PaymentMessage.from(payment);
        runAfterCommit(() -> publishSafely(message));                // never breaks the payment
    }
}

@Component
@ConditionalOnProperty(name = "paylink.events.mode", havingValue = "rabbit")
public class PaymentEventListener {                                   // the observer

    @RabbitListener(queues = RabbitEventsConfiguration.NOTIFICATION_QUEUE)
    public void onPaymentEvent(PaymentMessage message) {
        notificationService.notifyPayment(message);                   // SMS + push, retries
    }
}
```

Roles: **subject** = Payments (it announces "payment changed" through its port);
**observers** = queues bound to `payment.#` (today Notifications; tomorrow, for example, daily
totals) - adding one needs no change in Payments.

## 6. Tests

`PaymentEventNotifierTest` (is `@Primary`, publishes the right data, waits for commit, a broken
publisher never reaches the payment), `PaymentEventListenerTest`, `RabbitPaymentEventPublisherTest`,
`RabbitEventsConfigurationTest`, `NotificationServiceTest` (hard cases 3 and 5).
