# Design pattern note — State (payment lifecycle)

**Author:** Sandra Fahmy (Member 2 — Payment Processing, Fees and Fraud)
**Requirement:** FR-11 (payment state machine), hard cases 2, 3 and 6
**Code:** `com.paylink.payments.domain` — `PaymentLifecycle`, `PaymentState` and one class per state
**Commits:** red `b0f0a7c` → green `8668b8a` (code before) → refactor `21fc4cf` (final code)

## 1. The problem

A payment moves through 8 states (Initiated, FundsHeld, SentToBiller, Completed, Failed,
Unknown, Rejected, Refunded). Only 9 moves are allowed (requirements section 4), and
Completed, Rejected and Refunded are final. Two rules matter most for money:

- **Unknown is never refunded automatically**: after a timeout we do not know if the
  biller was paid, so the money must stay held.
- **A Completed payment stays Completed**: a duplicate "success" callback must not
  settle the payment twice.

Every action (hold, send, complete, fail, refund…) must check the current state.

## 2. Code before (green step, commit `8668b8a`)

One class, one `if` per action, each listing the states that allow it:

```java
public void complete() {
    if (status != PaymentStatus.SENT_TO_BILLER
            && status != PaymentStatus.UNKNOWN) {
        throw new InvalidPaymentTransitionException(status, "complete");
    }
    moveTo(PaymentStatus.COMPLETED, "Biller confirmed payment");
}

public void refund() {
    if (status != PaymentStatus.FAILED) {
        throw new InvalidPaymentTransitionException(status, "refund");
    }
    moveTo(PaymentStatus.REFUNDED, "Hold released");
}
```

It passed all 16 tests, but the rules for one state are spread over 7 methods. To
answer "what can an Unknown payment do?" you must read every method, and a new state
means editing all of them.

## 3. AI prompt

Tool: Claude (claude.ai), Claude Opus 5.5. My message that started the cycle:

> okay lets complete

(In context: continue with the second TDD cycle, the payment state machine, which the
AI had listed as "State pattern" in the work plan.) The AI proposed the three TDD steps:
tests first, the simple `if` version as green, and the State pattern as the refactor.

## 4. My critique of the AI's refactoring

| Point | Verdict |
|---|---|
| Each state becomes a small class that overrides only the actions it allows; everything else is rejected once, in the `PaymentState` base class. "Unknown is never refunded" is now visible in one place: `UnknownState` simply has no `refund()`. | **Accepted** — this is the real benefit. |
| Final states share a `FinalPaymentState` parent that allows nothing. | **Accepted** — removes three copies of the same rule. |
| The behaviour must not change: the same 16 tests had to pass before and after. | **Checked** — 16/16 before and after, and `clean verify` green. |
| The refactor creates a new state object on every transition (`new CompletedState()`), although the states hold no data and could be shared single instances. | **Kept, noted as a trade-off** — simpler to read; the cost is negligible at our volume. |
| `PaymentState.of(status)` still contains a `switch` over all 8 statuses, so a new state needs a new class **and** one new line there. | **Accepted as a known limitation** — the switch is the only place that maps the saved database status back to a state object (`PaymentLifecycle.resume`). |
| The state classes are package-private, so code outside `payments.domain` can only use `PaymentLifecycle`. | **Accepted** — nobody can skip the rules by creating a state directly. |

## 5. Final code (refactor, commit `21fc4cf`)

```java
abstract class PaymentState {
    abstract PaymentStatus status();
    boolean isFinal() { return false; }
    PaymentState complete() { throw notAllowed("complete"); }
    PaymentState refund()   { throw notAllowed("refund"); }
    // ... one method per action, all "not allowed" by default
}

class UnknownState extends PaymentState {
    PaymentStatus status() { return PaymentStatus.UNKNOWN; }
    PaymentState complete() { return new CompletedState(); }
    PaymentState fail()     { return new FailedState(); }
    // no refund(): an Unknown payment is never refunded automatically
}
```

`PaymentLifecycle` only records each transition (later saved as `payment_events` rows);
the current state object decides what is allowed. The `Payment` entity (cycle 4) uses
the same lifecycle, so the rules apply to saved payments too, and the duplicate-callback
case (hard case 6) is refused by `CompletedState`.
