# ADR-001: Architecture style

- **Status:** Accepted (decided in Phase 1, confirmed in Phase 2)
- **Date:** 17 December 2026 (decision from Phase 1, `docs/architecture.md`)
- **Owner:** Menna Ehab (Member 3, architecture and database in Phase 1)
- **Drafted by:** Youssef Ghonim (Member 4) with Claude Opus 5.5; reviewed and approved by the owner
- **Related:** ADR-002 (how modules communicate), ADR-003 (who owns which data)

## Context

PayLink lets customers and agents pay bills from a wallet. It has clear business areas
(accounts and wallet, payments, fees, fraud checks, biller catalog and integrations,
notifications, reconciliation) and strict rules: no double charges, no negative balance,
every money movement audited, and a new biller must touch only the biller integration and
configuration (hard case 8).

Our situation:
- a team of 4 students with one semester, each member owning one area;
- one PostgreSQL database and one laptop to run the whole system;
- the brief asks for tests, a CI/CD pipeline, Docker Compose and at least 5 design patterns;
- some steps must be atomic across areas (hold money, call the biller, settle or release).

## Options

### Option A: plain layered monolith (one application, layers only)
One application with `controller`, `service` and `repository` packages for the whole system.

- + Fastest to start; every Spring tutorial looks like this.
- − No borders between business areas: any service can use any repository or table, so
  areas get tangled and changes spread (for example, a new biller would touch payment code).
- − Four people working in the same packages causes many merge conflicts.
- − Hard to move one area (Notifications) to events later.

### Option B: microservices (one service and database per area)
Separate Spring Boot applications for accounts, payments, billers, notifications, etc.,
talking over HTTP or a message broker.

- + Each area can be deployed and scaled on its own; strong borders.
- + A crash in one service does not stop the others.
- − Holding money, calling the biller and settling would become a distributed transaction
  (sagas, compensations), which is much harder to get right for "no double charge" and
  "no negative balance".
- − Many containers, databases, configurations and pipelines to run on one laptop.
- − Much more testing and deployment work than four students can finish in one semester.

### Option C: layered modular monolith (chosen)
One deployable Spring Boot application, split into modules `com.paylink.<module>`, each with
`api`, `application`, `domain` and `infrastructure` layers. Modules call each other only
through **ports** (interfaces) implemented by **adapters**.

- + One build, one deployment, one database transaction for a whole payment, so the money
  rules are simple to keep.
- + Clear ownership: each member owns modules and their tables; few merge conflicts.
- + Borders are real: a new biller is a new adapter plus configuration (proven by the
  ElectroCo v2 change, which only changed `com.paylink.billers`).
- + The domain layer has no framework code, so the rules are easy to unit test (70% coverage
  gate on domain logic in CI).
- + A module can later become event-driven or be split out (ADR-002 did this for
  Notifications and Reconciliation).
- − Everything is deployed together: a bug in one module needs a new release of the whole app.
- − One process: modules cannot be scaled separately, and an out-of-memory error stops all.
- − The borders are kept by discipline and code review; the compiler does not stop a module
  from importing another module's class.

## Decision

We use a **layered modular monolith** (Option C). Each module keeps the four layers; other
modules are used only through ports; a member replacing a placeholder adapter marks the new
bean `@Primary`. Notifications and Reconciliation receive events through RabbitMQ (ADR-002).

## Consequences

- One Docker image (`paylink-app`) plus PostgreSQL and RabbitMQ in `docker-compose.yml`.
- Each module has its own security filter chain (`@Order(1)` to `@Order(7)`) so members do not
  edit one shared security file.
- Splitting a module into a service later means: replace the port's adapter by an HTTP or event
  client, and give the module its own database (see ADR-003).
- Load test (see `docs/member4_Docs/load-test.md`): one instance handles 20 payments per second
  on a laptop but not the 100/s target; with this style the next step is to run more copies of
  the same app behind a load balancer, not to split it into services.
