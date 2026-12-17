# Design pattern note — Factory (choosing the biller adapter)

**Author:** Menna (Member 3 — Biller Catalog and External Integrations)
**Requirements:** FR-15, hard case #8 (a new biller needs only a new integration and configuration)
**Code:** `com.paylink.billers.integration.BillerAdapterFactory`, `BillerIntegrationGateway`, `BillerIntegrationConfiguration`
**Commits:** red `9ab1d07` → green `4be2512`

## 1. The problem

A payment knows only its service; the catalog turns that into a biller code
(`ELECTROCO`, `AQUACO`, `TOPUPNET`). Something must turn the code into the right
adapter. If that "something" is a `switch` on biller codes, adding a biller means
editing it, and every place that needs an adapter (payment, inquiry, re-query) repeats
the `switch`.

## 2. Code before (illustration, not committed)

```java
BillerAdapter adapterFor(String code) {
    switch (code) {
        case "ELECTROCO": return new ElectroCoAdapter(...);
        case "AQUACO":    return new AquaCoAdapter(...);
        case "TOPUPNET":  return new TopUpNetAdapter(...);
        default: throw new IllegalArgumentException(code);
    }
}
```

## 3. Code after

```java
@Component
public class BillerAdapterFactory {

    private final Map<String, BillerAdapter> adaptersByCode = new HashMap<>();

    public BillerAdapterFactory(List<BillerAdapter> adapters) {   // Spring passes every adapter
        for (BillerAdapter adapter : adapters) {
            if (adaptersByCode.putIfAbsent(adapter.billerCode(), adapter) != null) {
                throw new IllegalStateException("Two adapters for biller " + adapter.billerCode());
            }
        }
    }

    public BillerAdapter adapterFor(String billerCode) { ... }    // UnknownBillerException if none
}
```

Three users ask the factory and never name a concrete adapter:

- `BillerIntegrationGateway.pay` — sending a payment (an unknown biller is refused
  safely: nothing was sent, so the hold is released);
- `BillInquiryService.inquire` — bill inquiry (an unknown biller answers 503
  "not answering right now");
- `PaymentRetryService` — re-querying Unknown payments.

A second, smaller factory decision sits in `BillerIntegrationConfiguration.electroCoApi`:
it builds the v1 or v2 ElectroCo wire from the `paylink.billers.electroco.version`
setting.

## 4. Hard case #8 — adding a biller

Shown during cycle 8 on the running application: an admin added `NETCO` with a service
through `POST /api/admin/billers` and `/services`. Without an adapter, an inquiry
answered 503 and a payment would be refused, so nothing breaks. Connecting NetCo needs:

1. a `NetCoAdapter implements BillerAdapter` marked `@Component` (and its wire);
2. its URL in the configuration;
3. a fee rule for the service (Member 2's `/api/admin/fee-rules`).

No change to the factory, the gateway, the payment flow or the other adapters.

## 5. Tests

`BillerAdapterFactoryTest` (3): the right adapter by code; unknown code refused; two
adapters for one code refused at start-up. `BillerIntegrationGatewayTest` (3): routing,
unknown biller refused, unexpected crash treated as no answer.

## 6. Trade-offs

The factory relies on Spring collecting the adapters, so a forgotten `@Component` shows
up only as "no integration for biller X". The start-up check for duplicate codes and
the safe refusal for unknown codes keep that mistake from losing money.
