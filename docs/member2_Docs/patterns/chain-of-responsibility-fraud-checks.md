# Design pattern note — Chain of Responsibility (fraud and limit checks)

**Author:** Sandra Fahmy (Member 2 — Payment Processing, Fees and Fraud)
**Requirements:** FR-18 (payment limits), FR-19 (velocity rule), FR-21 (blocked accounts)
**Code:** `com.paylink.fraud.domain` — `FraudCheck`, `AccountStatusCheck`, `PaymentAmountCheck`,
`DailyLimitCheck`, `VelocityCheck`, `FraudScreening`
**Commits:** red → green `962b3ae` (code before) → refactor "Refactor fraud checks to Chain of Responsibility" (final code)

## 1. The problem

Before money is held, a payment must pass four checks, in this order, and the first
failure decides the answer:

1. the account is not blocked or temporarily suspended;
2. the bill is between 5 and 10,000 EGP;
3. today's total stays within 5,000 (basic) or 30,000 (verified) EGP — bill amount only,
   including held payments (decisions A-03, A-04);
4. no more than 5 payments in 60 seconds; the 6th is rejected **and** the account is
   suspended for 10 minutes.

All numbers come from `FraudLimits` (in cycle 5, from `system_settings`).

## 2. Code before (green step, commit `962b3ae`)

One method with four `if` blocks, each returning early:

```java
public FraudCheckResult screen(PaymentCheckRequest request) {
    // 1. Blocked or suspended account
    if (request.accountBlocked()) {
        return FraudCheckResult.reject("Account is blocked or temporarily suspended");
    }
    // 2. Single payment limits
    BigDecimal amount = request.billAmount();
    if (amount.compareTo(limits.minPayment()) < 0
            || amount.compareTo(limits.maxPayment()) > 0) {
        return FraudCheckResult.reject("Amount must be between ...");
    }
    // 3. Daily limit ...   4. Velocity ...
    return FraudCheckResult.approve();
}
```

It passed all 15 tests, but every new fraud rule means editing this growing method,
between rules that already work.

## 3. AI prompt

Tool: Claude (claude.ai), Claude Opus 5.5. My message that started the cycle:

> okay lets continue with third cycle

and, during the cycle, my request for explanations:

> okay i dont just want you to give m steps to go through i want explanation of every step to understand what iam actually doing

The AI proposed the same three TDD steps as for the State pattern: tests, the simple
`if` version, then the Chain of Responsibility as the refactor.

## 4. My critique of the AI's refactoring

| Point | Verdict |
|---|---|
| Each rule is its own class; the shared `check()` in the `FraudCheck` parent runs the rule and passes the request on only if it was approved. A new rule (for example "no payments above 2,000 at night") is one new class and one `.linkWith(...)` line. | **Accepted.** |
| The stopping logic is written once (`if (!result.approved() \|\| next == null) return result;`), not in every rule. | **Accepted.** |
| Behaviour must not change: the same 15 tests before and after, including `shouldStopAtFirstFailedCheck`. | **Checked** — 15/15 before and after, `clean verify` green. |
| The order of the checks is fixed in the `FraudScreening` constructor. | **Accepted** — the order is a business rule (a blocked account is reported as blocked, not as "too many payments"). |
| A payment rejected early (for example, amount too small) never reaches the velocity check, so many rejected attempts do not trigger the 10-minute suspension. | **Known limitation, accepted** — the velocity count in `PaymentRepository` counts every saved attempt, including rejected ones, so the next attempt is still counted; documented for the team. |
| The checks receive a prepared `PaymentCheckRequest` instead of reading the database themselves. | **Accepted** — the chain stays pure and fast to test; the payment service (cycle 6) gathers "spent today" and "payments in the last 60 seconds" before the payment is saved, so it does not count itself. |

## 5. Final code

```java
abstract class FraudCheck {
    private FraudCheck next;

    FraudCheck linkWith(FraudCheck nextCheck) {
        this.next = nextCheck;
        return nextCheck;
    }

    FraudCheckResult check(PaymentCheckRequest request) {
        FraudCheckResult result = evaluate(request);
        if (!result.approved() || next == null) {
            return result;
        }
        return next.check(request);
    }

    abstract FraudCheckResult evaluate(PaymentCheckRequest request);
}

// FraudScreening builds the chain
firstCheck = new AccountStatusCheck();
firstCheck
        .linkWith(new PaymentAmountCheck(limits))
        .linkWith(new DailyLimitCheck(limits))
        .linkWith(new VelocityCheck(limits));
```
