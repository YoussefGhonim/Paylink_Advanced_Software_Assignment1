# ADR-003: Who owns which data

- **Status:** Accepted (Phase 2)
- **Date:** 17 December 2026
- **Owner:** Yahia Ahmed (Member 1, accounts, wallet, ledger and audit data)
- **Drafted by:** Youssef Ghonim (Member 4) with Claude Opus 5.5; reviewed and approved by the owner
- **Related:** ADR-001 (architecture style), ADR-002 (how modules communicate),
  `docs/design/database-erd.mmd`, `docs/architecture.md` section 1 rules 1-3

## Context

PayLink is one application (ADR-001) with many modules that all need data: payments need
wallets and biller services, notifications need the customer's phone, reconciliation needs
payments and billers. Money must stay correct (no double charge, no negative balance) and
every money movement must be audited. Four members create tables at the same time, and the
schema must be created the same way everywhere (laptop, CI, Docker).

## Options

### Option A: one shared schema, any module reads and writes any table
- + Simple: any query is possible, no extra interfaces.
- − Nobody is responsible for a table; one module can break another's rules (for example,
  change a balance without a ledger entry).
- − Changing a table means checking the whole code base.

### Option B: database per module (as in microservices)
- + Strongest isolation; a module can change its tables freely.
- − No foreign keys and no single transaction across modules: holding money and creating the
  payment could not be atomic, which risks double charges or lost holds.
- − Several databases to run, migrate and back up on one laptop.

### Option C: one database, every table owned by exactly one module (chosen)
One PostgreSQL database. Each table has one owner module; **only the owner writes to it**.
Other modules get data through the owner's ports. Each member's migrations use their own
Flyway version range.

- + One transaction for a whole payment; foreign keys keep the data consistent.
- + Clear responsibility per table; members do not overwrite each other's migrations.
- + Simple to run: one database in Docker Compose and in CI.
- − Foreign keys between modules couple their tables (for example, `payments.service_id`
  references `biller_services`), so deleting or renaming such tables needs both owners.
- − The rule is kept by code review, not by the database (all modules use the same user).

## Decision

**Option C.** Ownership, as built:

| Owner (module) | Tables | Flyway versions |
| --- | --- | --- |
| Accounts, wallet, ledger, audit (Member 1) | `users`, `wallets`, `wallet_holds`, `ledger_entries`, `audit_logs` | V1-V9 |
| Payments, fees, fraud, settings (Member 2) | `payments`, `payment_events`, `fee_rules`, `promotions`, `system_settings` | V10-V19 |
| Biller catalog and integrations (Member 3) | `billers`, `biller_services`, `service_input_fields`, `biller_callbacks` | V20-V29 |
| Notifications and reconciliation (Member 4) | `notifications`, `settlement_files`, `reconciliation_items` | V30 and up |

Rules:
1. Only the owner writes to its tables. Money changes only through Accounts (ledger entries,
   holds); payment status changes only through Payments (or Member 3's `PaymentUpdates` port).
2. Other modules use the owner's ports. **Read-only access** to another module's table from an
   `infrastructure` adapter is allowed when no port exists, and is written down here:
   - Notifications reads a customer's phone with Member 1's `UserAccountRepository`
     (`AccountCustomerContacts`);
   - Reconciliation reads payments, `biller_services` and `billers` with its own read-only
     queries (`ReconciliationPaymentQueries`), but changes Unknown payments only through
     `PaymentUpdates`.
3. Foreign keys across modules are allowed (they protect consistency), for example
   `payments` -> `wallets`, `users`, `biller_services`; `notifications` -> `payments`, `users`;
   `settlement_files` -> `billers`; `reconciliation_items` -> `payments`.
4. Schema changes only through Flyway migrations in the owner's version range;
   `spring.jpa.hibernate.ddl-auto=none` (and `validate` in the integration tests).
5. Money is `NUMERIC(19,2)` / `BigDecimal`, never floating point. Audit values are JSONB.

## Consequences

- One database in `docker-compose.yml` and one PostgreSQL service container in CI.
- Integration tests that commit data must delete rows in foreign-key order and know about other
  modules' tables (we saw this when Member 2's `PaymentFlowIT` clean-up had to delete the new
  `notifications` rows first).
- To split a module into its own service later, its cross-module foreign keys must be replaced
  by IDs checked through the owner's API, and its read-only queries by ports or events.
