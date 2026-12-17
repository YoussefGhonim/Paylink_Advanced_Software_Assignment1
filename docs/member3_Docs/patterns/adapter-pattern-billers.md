# Design pattern note — Adapter (biller integrations)

**Author:** Menna (Member 3 — Biller Catalog and External Integrations)
**Requirements:** FR-13 (timeouts and re-queries), FR-14 (callbacks), FR-15 (at least 3 billers with different formats), ElectroCo v2 change request
**Code:** `com.paylink.billers.integration` — `BillerAdapter`, `ElectroCoAdapter`, `AquaCoAdapter`, `TopUpNetAdapter`, the `*Api` interfaces and their `Rest*Api` implementations
**Commits:** red `9ab1d07` → green `4be2512` → refactor `9c686b5`; extended in cycles 4 (`1b08669`), 6 (`128b2c6`) and 7 (`9352ef1`)

## 1. The problem

Member 2's payment flow needs one thing from a biller: "pay this, and tell me one of
four outcomes" (`SUCCESS`, `REFUSED`, `PENDING`, `TIMEOUT`). The three billers of the
brief (section 2.4) speak completely different languages:

| Biller | Format | Field names | Answer |
| --- | --- | --- | --- |
| ElectroCo | REST/JSON, fast | `meterNumber`, `amount` (pounds) | `PAID` / `REJECTED` + error code |
| AquaCo | SOAP-style XML, 2–4 s | `AccountNo`, `PaidAmt`, `TxnRef` | `ResultCode` 0 / 101 / 205 / 300 … |
| TopUpNet | REST/JSON, asynchronous | `phoneNumber`, `callbackUrl` | `ACCEPTED` now, result later by callback |

If the payment code talked to them directly, every biller detail (XML parsing, AquaCo's
number codes, TopUpNet's callbacks, ElectroCo v2's piasters and signatures) would leak
into `PaymentService`, and every change at a biller would mean changing payment code.

## 2. Code before (illustration, not committed)

```java
BillerResult pay(String billerCode, Payment payment) {
    if (billerCode.equals("ELECTROCO")) {
        // build JSON, POST, read "status"
    } else if (billerCode.equals("AQUACO")) {
        // build XML, POST, parse ResultCode: "0" ok, "205" too much ...
    } else if (billerCode.equals("TOPUPNET")) {
        // POST with callback URL, "ACCEPTED" means wait
    }
    throw new IllegalArgumentException("Unknown biller");
}
```

## 3. Code after

```text
PaymentService (Member 2) ──► BillerGateway (port)
                                   ▲
                    BillerIntegrationGateway (@Primary)
                                   │ asks BillerAdapterFactory
             ┌─────────────────────┼─────────────────────┐
     ElectroCoAdapter        AquaCoAdapter         TopUpNetAdapter      ← adapters (translate)
             │                     │                     │
       ElectroCoApi            AquaCoApi            TopUpNetApi         ← wires (send)
   RestElectroCoApi (v1)    RestAquaCoApi         RestTopUpNetApi
   RestElectroCoV2Api (v2)
```

Every adapter implements the same target interface:

```java
public interface BillerAdapter {
    String billerCode();
    BillerResult pay(BillerPaymentRequest request);
    default BillLookup inquire(Map<String, String> input) { return BillLookup.noBill(); }
    default BillerResult checkStatus(String paymentReference) { return BillerResult.timeout(); }
}
```

Each adapter does only translation: PayLink's request → the biller's fields, and the
biller's answer → one of PayLink's outcomes. For example in `AquaCoAdapter`:
`ResultCode` `0` → `SUCCESS`, `102` on a status check → `REFUSED` ("no record"), any
other code → `REFUSED` with AquaCo's code, no or unreadable answer → `TIMEOUT`.

The sending is a second, smaller interface per biller (`ElectroCoApi`, `AquaCoApi`,
`TopUpNetApi`). Tests give the adapter a fake wire; the application gives it the HTTP
one. That is why every adapter can be tested without a network.

## 4. Why it is worth it — the ElectroCo v2 change request

ElectroCo changed its field names, moved amounts from pounds to piasters and required a
signature on every request. The brief says only the ElectroCo integration may change.
What changed (cycle 7, commits `9963da4`, `9352ef1`, `0442b23`):

- new classes in `integration/electroco/v2` (`RestElectroCoV2Api`, `ElectroCoV2Translator`, `ElectroCoV2Signing`);
- one setting chooses the version: `paylink.billers.electroco.version=v2` (default).

What did **not** change: `ElectroCoAdapter`, `PaymentService`, the other billers, and
`ElectroCoAdapterTest` — its 11 tests passed unchanged in the red step of cycle 7.

## 5. Tests

| Test class | What it shows |
| --- | --- |
| `ElectroCoAdapterTest` (11) | own field names; PAID→success; REJECTED→refused; late answer→TIMEOUT (hard case #2); inquiry; re-query |
| `AquaCoAdapterTest` (10) | XML with AquaCo's names; code 0→success; 205→refused (hard case #3); no / broken answer→TIMEOUT; inquiry; status check |
| `TopUpNetAdapterTest` (7) | callback URL sent; ACCEPTED→PENDING; rejected→refused; no bill (customer chooses the amount) |
| `ElectroCoV2TranslatorTest` (6) | pounds↔piasters, a part of a piaster is refused, v2 names |

Checked end to end on a real PostgreSQL with the fake billers: a completed ElectroCo
payment, an AquaCo refusal (205) with the hold released, a pending TopUpNet recharge,
and a late ElectroCo answer that became Unknown and was completed by the re-query.

## 6. Trade-offs

- More classes (adapter + wire + records per biller) than one big method. Accepted:
  each class is small and the v2 change touched only one folder.
- `TIMEOUT` is used for "no clear answer" of any kind (no answer, broken XML, server
  error), because in all these cases PayLink cannot know whether money moved; the
  payment becomes Unknown and is asked about again, which is the safe choice.
