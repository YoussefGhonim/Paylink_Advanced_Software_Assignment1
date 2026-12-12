# Design pattern note — Strategy (service fees) with Factory

**Author:** Sandra Fahmy (Member 2 — Payment Processing, Fees and Fraud)
**Requirements:** FR-16 (fees), FR-24 (change fees without redeployment)
**Code:** `com.paylink.fees.domain` — `FeeStrategy`, `FixedFeeStrategy`, `PercentageFeeStrategy`,
`TieredFeeStrategy`, `FeePolicy`, `FeeStrategyFactory`
**Commits:** red `3e93a88` → green `32a01c1` → refactor `f494993`; Factory in cycle 5

## 1. The problem

Each service is charged differently:

- electricity and water: fixed 2.50 EGP;
- mobile top-up: 1.5% of the amount, at least 1 EGP;
- internet: 2 EGP up to 200 EGP, 4 EGP above;
- a promotion can make the fee 0 for one biller during a date range.

Administrators must be able to change these rules (FR-24), and the payment code should
not care which rule applies.

## 2. Code before

Unlike the State and Chain notes, the Strategy structure was chosen from the first
cycle, so there is no committed "before" version. The design it replaced is the obvious
single method that the payment code would otherwise contain (illustration, not
committed):

```java
BigDecimal fee(String service, BigDecimal amount) {
    if (service.equals("ELECTRICITY") || service.equals("WATER")) {
        return new BigDecimal("2.50");
    } else if (service.equals("MOBILE")) {
        return amount.multiply(new BigDecimal("0.015")).max(BigDecimal.ONE);
    } else if (service.equals("INTERNET")) {
        return amount.compareTo(new BigDecimal("200")) <= 0
                ? new BigDecimal("2") : new BigDecimal("4");
    }
    throw new IllegalArgumentException("Unknown service");
}
```

Every new fee rule would mean editing this method, and the numbers are hard-coded
(against TR-06).

The **real refactor** in this cycle (green `32a01c1` → refactor `f494993`) removed
duplication *between* the strategies: each class repeated the same amount check and the
same rounding, which moved into one `MoneyRules` helper.

## 3. AI prompt

Tool: Claude (claude.ai), Claude Opus 5.5. My message that started the cycle:

> okay this is after member one made his updates lets start our work

The AI proposed one `FeeStrategy` interface with a class per fee type, a `FeePolicy` that
applies promotions first, and later (cycle 5, my message "done") a `FeeStrategyFactory`
that builds the right strategy from a `fee_rules` database row.

## 4. My critique of the AI's design and refactoring

| Point | Verdict |
|---|---|
| One class per fee rule; adding "5 EGP + 1%" means one new class and no change to existing ones (open/closed principle). | **Accepted.** |
| The numbers are constructor values, not constants; in cycle 5 they come from the database, so an admin's change applies to the next quote without a restart. | **Accepted** — required by FR-24 / TR-06. |
| The refactor extracted `MoneyRules` (amount check + HALF_UP rounding to 2 decimals, decision A-08) out of three classes. Behaviour unchanged: 20/20 tests before and after. | **Accepted.** |
| `FeePolicy` calculates the normal fee even when a promotion applies. That looks wasteful. | **Kept on purpose** — it still validates the amount, so an invalid amount is refused even during a promotion. |
| The Factory still has a `switch` on the fee type, so a new type needs one new case there. | **Accepted as a known limitation** — it is the single place where database data becomes behaviour; the payment code never changes. |
| `FeePromotion` stores the biller **code**, while the Phase 1 ERD links promotions to `billers.id`. | **Changed on purpose** — Member 3's billers table does not exist yet; codes (ELECTROCO, AQUACO, TOPUPNET) are unique and match the domain `Promotion`. |
| A fee rule's amounts are `updatable = false`: to change a fee, the admin saves a new rule and the old one is deactivated. | **Accepted** — old rules remain as history; the database allows only one active rule per service. |

## 5. Final code

```java
public interface FeeStrategy {
    BigDecimal calculate(BigDecimal amount);
}

public class TieredFeeStrategy implements FeeStrategy {
    public BigDecimal calculate(BigDecimal amount) {
        MoneyRules.requirePositiveAmount(amount);
        boolean upToThreshold = amount.compareTo(threshold) <= 0;
        return upToThreshold ? feeUpToThreshold : feeAboveThreshold;
    }
}

// cycle 5: a database row becomes the right strategy
public static FeeStrategy create(FeeRule rule) {
    return switch (rule.getFeeType()) {
        case FIXED -> new FixedFeeStrategy(rule.getFixedAmount());
        case PERCENTAGE -> new PercentageFeeStrategy(rule.getPercentage(), rule.getMinFee());
        case TIERED -> new TieredFeeStrategy(
                rule.getTierThreshold(), rule.getFeeBelowThreshold(), rule.getFeeAboveThreshold());
    };
}
```
