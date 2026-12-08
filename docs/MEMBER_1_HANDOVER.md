# PayLink — Member 1 Implementation Handover

## 1. Contribution Overview

**Member:** Member 1 — Accounts, Wallet and Ledger

**Original branch:** `feature/accounts-wallet`

**Integration fixes branch:** `fix/accounts-wallet-integration`

**Phase:** Phase 2 — Implementation

### Implemented Requirements

| Requirement | Implementation |
|---|---|
| FR-1 | Basic customer registration |
| FR-2 | Customer verification |
| FR-3 | Wallet balance and transaction history |
| FR-4 | Simulated card and agent cash top-ups |
| FR-5 | Ledger-based wallet balance calculation |
| FR-12 | Wallet fund reservation, capture and release |
| FR-21 | Customer blocking and unblocking |
| FR-25 | Audit logging |

Additional implementation includes authentication, role-based authorization, CSRF protection, duplicate funding prevention, fee calculation and payment settlement.

## 2. Technologies

- Java 21
- Spring Boot
- Spring Data JPA
- Spring Security
- PostgreSQL
- Flyway
- Maven
- JUnit and Mockito
- Checkstyle

## 3. Module Structure

| Package | Responsibility |
|---|---|
| accounts.api | REST controllers and request/response DTOs |
| accounts.application | Account, wallet, funding and settlement services |
| accounts.domain | Entities and enums |
| accounts.infrastructure | Database repositories |
| accounts.security | Authentication and authorization |
| audit | Audit logging and persistence |

## 4. Database Migrations

| Migration | Description |
|---|---|
| V1__create_accounts.sql | Users and wallets |
| V2__create_audit_logs.sql | Audit logs |
| V3__create_wallet_ledger.sql | Wallet holds and ledger entries |
| V4__add_funding_reference.sql | Duplicate funding protection |
| V5__separate_account_suspension.sql | Separate temporary suspension from permanent blocking |
| V6__create_platform_wallet.sql | Provision dedicated platform account and wallet |

Wallet balances are calculated from ledger entries rather than stored as mutable balance columns.

Monetary values use BigDecimal and PostgreSQL NUMERIC(19,2).

## 5. REST API Endpoints

| Method | Endpoint | Authorized Role |
|---|---|---|
| POST | /api/accounts/register | Public |
| POST | /api/accounts/{id}/verify | ADMIN |
| POST | /api/accounts/{id}/block | SUPPORT |
| POST | /api/accounts/{id}/unblock | SUPPORT |
| GET | /api/wallet/balance | CUSTOMER |
| GET | /api/wallet/history | CUSTOMER |
| POST | /api/wallet/top-up/card | CUSTOMER |
| POST | /api/wallet/top-up/cash | AGENT |

Authentication uses HTTP Basic with the registered phone number and password.

Passwords are hashed using BCrypt. Customer wallet endpoints resolve the wallet belonging to the authenticated customer.

State-changing requests require CSRF protection.

## 6. Integration Guide for Member 2

The payment module should use WalletService and PaymentSettlementService through dependency injection.

### 6.1 Reserve Payment Funds

`walletService.holdFunds(walletId, paymentId, amount, actorId)`

- Checks available balance.
- Rejects insufficient funds.
- Transfers the amount from AVAILABLE to HELD.
- Prevents duplicate reservations for the same payment.
- Uses pessimistic wallet locking.

The reserved amount should include the bill amount and applicable service fee.

### 6.2 Release Payment Funds

`walletService.releaseFunds(walletId, paymentId, actorId)`

- Returns reserved funds to the available balance.
- Marks the hold as RELEASED.
- Prevents repeated releases.

Use this operation when the payment definitively fails.

### 6.3 Capture Payment Funds

`walletService.captureFunds(walletId, paymentId, actorId)`

- Deducts reserved funds from the held balance.
- Marks the hold as CAPTURED.
- Prevents repeated captures.

For successful payments requiring fee distribution, use PaymentSettlementService instead of calling captureFunds separately.

### 6.4 Successful Payment Settlement

`paymentSettlementService.settleSuccessfulPayment(paymentId, customerWalletId, agentWalletId, platformWalletId, billAmount, serviceFee, commissionRate, actorId)`

This operation performs:

- Customer fund capture.
- Agent commission allocation, when applicable.
- Platform fee income allocation.
- Audit logging.

The default agent commission is 40% of the service fee. The commission rate must be supplied from the payment module configuration rather than hardcoded. Pass 0.40 for the default rate. The remaining fee is allocated to the platform wallet. Preserve the applicable rate for settlement retries.

For direct customer payments, pass null as agentWalletId.

### 6.5 Payment Outcome Handling

| Payment Outcome | Wallet Operation |
|---|---|
| Before sending payment to biller | Reserve funds |
| Confirmed success | Settle successful payment |
| Definitive failure | Release funds |
| Unknown outcome | Keep funds held until reconciliation |

Do not hold a database wallet lock while waiting for an external biller response.

### 6.6 Integration Responsibilities

- Coordinate payment foreign keys with the payment module.
- Coordinate Flyway migration versions: Member 1 uses V1-V9, Member 2 uses V10-V19, Member 3 uses V20-V29, and Member 4 uses V30 onward. Coordinate migration execution order before deployment.
- Retrieve the dedicated platform wallet ID using PlatformWalletService.getPlatformWalletId(). Migration V6 provisions this wallet automatically.
- Extend SecurityConfig with the payment module's authorized endpoints.
- Coordinate transaction boundaries and payment state transitions.
- Implement payment-specific limits and velocity rules in the payment module.


### 6.7 Temporary Customer Suspension

`accountService.suspendCustomer(customerId, until, reason)`

- Member 2 implements the payment velocity detection rules.
- More than five payments within 60 seconds triggers a ten-minute suspension.
- Temporary suspension is separate from permanent support blocking.
- Suspended customers can authenticate and view wallet balances and history.
- Suspended customers cannot initiate new fund reservations or top-ups.
- Existing payment holds can still be captured or released.
- Suspension expiration is evaluated automatically.
- A repeated suspension cannot shorten an existing suspension.
- Suspension does not remove a permanent account block.

The top-up restriction is an additional protective design decision and should be confirmed with the team.

### 6.8 Insufficient Funds Handling

WalletService.holdFunds throws InsufficientFundsException when the available balance is insufficient.

Member 2 must handle this exception and ensure the Rejected payment state is persisted using an appropriate transaction boundary.

Catching the exception inside a transaction that has already been marked rollback-only is not sufficient.

Do not introduce independent wallet transactions without reviewing payment atomicity and rollback behavior.

### 6.9 Platform Wallet and Commission

`platformWalletService.getPlatformWalletId()`

`feeCalculator.calculate(serviceFee, agentAssisted, commissionRate)`

- Migration V6 provisions one dedicated platform account and wallet.
- The platform account has the FINANCE role and cannot authenticate or be unblocked.
- The platform wallet ID must not be hardcoded.
- Commission rates are supplied by Member 2 from configuration.
- Payment settlement validates that the destination is the dedicated platform wallet.
- Successful settlement captures customer funds and distributes applicable fees atomically.

### 6.10 Concurrency and Transaction Rules

- Wallet mutations acquire pessimistic wallet locks.
- Customer verification, blocking, unblocking and suspension use the same customer wallet lock.
- Customer state is refreshed after acquiring the lock to avoid stale cached account information.
- Callers must not have pending unflushed customer entity modifications when invoking operations that refresh the customer.
- All customer status changes should go through AccountService.
- Settlement locks multiple wallets in ascending wallet ID order.
- Do not hold wallet locks while waiting for external biller responses.
- Keep funds held for Unknown payments until reconciliation determines the outcome.

These concurrency mechanisms have passed standard unit tests. Actual PostgreSQL locking and transaction behavior still require integration testing.

### 6.11 Integration Responsibilities for Member 3

- Communicate confirmed biller success or definitive failure to the payment module.
- Use the payment module to coordinate settlement or fund release.
- Preserve wallet holds for Unknown outcomes.
- Do not independently modify wallet balances or ledger entries.
- Coordinate reconciliation and retry behavior with Member 2.

## 7. Audit Logging

AuditService records relevant account and wallet operations, including:

- Customer registration and verification.
- Customer blocking and unblocking.
- Temporary customer suspension and suspension extension.
- Wallet top-ups.
- Fund reservation, capture and release.
- Agent commission and platform fee income.

Audit records include the actor, action, affected entity, reason, timestamp and relevant old/new values.

## 8. Test-Driven Development

Three Red–Green–Refactor cycles were implemented.

| Feature | Red | Green | Refactor |
|---|---|---|---|
| Customer registration | 898e036 | cc0da90 | 39f9a4f |
| Customer verification | 81bf1bd | ce940d6 | 18dcbd7 |
| Wallet top-up | 12751d1 | b189114 | 8124919 |

AI assistance: ChatGPT GPT-6.2.

AI-assisted implementation commits identify the model used.

## 9. Standard Build Verification

Run on Windows:

```powershell
.\mvnw.cmd clean verify
```

Run on Linux:

```bash
./mvnw clean verify
```

Verified results:

| Metric | Result |
|---|---|
| Executed standard tests | 175 |
| Failures | 0 |
| Errors | 0 |
| Skipped tests among executed tests | 0 |
| Checkstyle violations | 0 |
| Maven build | SUCCESS |
| JAR packaging | SUCCESS |

Original verification commit: `b78e5c9`

Latest verified implementation commit: `96e0d38`

## 10. PostgreSQL Integration Testing — Member 4

The following integration test classes have been implemented:

| Class | Purpose |
|---|---|
| DatabaseIntegrationIT | Database connectivity and migrations |
| AccountPersistenceIT | Account and wallet persistence |
| WalletPersistenceIT | Ledger and wallet operations |
| TransactionRollbackIT | Transaction rollback on audit failure |
| WalletConcurrencyIT | Concurrent overspending prevention and stale customer suspension protection |

These tests require a dedicated PostgreSQL test database named `paylink_test`.

Configure the following environment variables using the actual test database credentials:

- PAYLINK_TEST_DB_URL
- PAYLINK_TEST_DB_USERNAME
- PAYLINK_TEST_DB_PASSWORD

Run on Windows:

```powershell
.\mvnw.cmd "-Dtest=*IT" test
```

Run on Linux:

```bash
./mvnw "-Dtest=*IT" test
```

Use a dedicated disposable test database and a restricted test database user. Do not execute these tests against production or shared development data.

The integration tests compile successfully but have not yet been executed against PostgreSQL because a local PostgreSQL environment was unavailable during Member 1 development.

The tests should be reviewed and updated when payment foreign keys and additional migrations are introduced.

## 11. Design Decisions

- Ledger entries use signed monetary amounts.
- AVAILABLE and HELD buckets represent wallet balances.
- Wallet mutations use pessimistic database locking.
- Funding references provide duplicate top-up protection.
- Payment holds support repeated requests without repeating completed financial movements.
- HTTP Basic authentication is used for the academic implementation and requires HTTPS outside local development.
- Card funding is simulated rather than connected to a real payment provider.
- A dedicated, non-login FINANCE account and platform wallet are provisioned by migration V6. Ordinary FINANCE wallets cannot receive platform fee settlements.

## 12. Remaining Integration Tasks and Limitations

- Execute all PostgreSQL integration tests.
- Verify database transaction rollback and concurrent wallet operations.
- Add payment foreign keys after the payment schema becomes available.
- Provision privileged operational accounts and verify the platform wallet created by migration V6.
- Execute PostgreSQL regression tests for account status consistency under concurrent blocking, suspension, verification and wallet operations.
- Verify cross-module payment settlement and reconciliation.
- Review database-level ledger immutability enforcement.
- Complete team-level end-to-end testing.

## 13. Implementation Status

The Member 1 core implementation is complete and has passed standard Maven build verification.

Final database and cross-module integration verification remains pending.

### Integration Correction History

| Commit | Correction |
|---|---|
| 3c281c4 | Remove redundant customer uniqueness validation |
| 0d6745f | Support configurable agent commission rates |
| 53b8c78 | Separate temporary suspension and permanent blocking |
| 5a54bdf | Provision dedicated platform wallet |
| 96e0d38 | Protect concurrent account and wallet operations |

All five implementation correction commits identify ChatGPT GPT-6.2 as the AI model used.

The standard test suite increased from 137 to 175 passing tests.

PostgreSQL integration tests remain unexecuted and require a configured test database.
