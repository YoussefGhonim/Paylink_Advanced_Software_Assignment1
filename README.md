
# PayLink – Digital Wallet and Bill Payment System

## 1. Project Overview

PayLink is a backend Digital Wallet and Bill Payment System that allows users to manage their wallets and pay different bills through a centralized platform.

The system is designed to support payments for services such as:
- Electricity
- Water
- Mobile services
- Internet services

It also considers payment failures, refunds, transaction tracking, wallet balance management, and settlement operations.

This project is developed as part of the Advanced Software Engineering course.

## 2. Quick start (two commands)

You only need **Git** and **Docker** (Docker Desktop on Windows/macOS). Java and Maven are not needed.

```bash
git clone https://github.com/YoussefGhonim/Paylink_Advanced_Software_Assignment1.git paylink && cd paylink
docker compose up --build -d
```

The first build downloads the base images and libraries, so it can take several minutes. Then:

| What | Where |
| --- | --- |
| Health check | http://localhost:8080/actuator/health -> `{"status":"UP"}` |
| API documentation (OpenAPI / Swagger UI) | http://localhost:8080/swagger-ui.html |
| OpenAPI JSON | http://localhost:8080/v3/api-docs |
| RabbitMQ web page | http://localhost:15672 (demo user `paylink` / `paylink123`) |

`docker compose up` starts three containers:

| Container | What it is |
| --- | --- |
| `paylink-app` | the Spring Boot application, including the mock billers ElectroCo, AquaCo and TopUpNet (`/mock/**`) |
| `paylink-db` | PostgreSQL 17 (Flyway creates the tables on start) |
| `paylink-rabbitmq` | RabbitMQ 4, the message broker for Notifications and Reconciliation events |

Stop everything with `docker compose down` (add `-v` to also delete the database data).

### Demo accounts

Customers register themselves. Example in Windows PowerShell (the session keeps the CSRF cookie):

```powershell
$s = New-Object Microsoft.PowerShell.Commands.WebRequestSession
$csrf = Invoke-RestMethod http://localhost:8080/api/csrf -WebSession $s
Invoke-RestMethod http://localhost:8080/api/accounts/register -Method Post -WebSession $s `
  -Headers @{ "X-XSRF-TOKEN" = $csrf.token } -ContentType "application/json" `
  -Body '{"fullName":"Demo Admin","phone":"01000000001","nationalId":"30001010000001","password":"DemoPass123"}'
```

Staff roles (ADMIN, SUPPORT, FINANCE, AGENT) are not created through the API. For a local demo,
promote a registered user in the database:

```bash
docker exec paylink-db psql -U paylink -d paylink -c "UPDATE users SET role = 'ADMIN' WHERE phone = '01000000001'"
```

All calls use HTTP Basic (phone + password). State-changing calls also need the `X-XSRF-TOKEN`
header: call `GET /api/csrf` first, and again after logging in.

## 3. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21, Spring Boot 4.2.0 | Backend application |
| PostgreSQL 17, Spring Data JPA, Flyway | Database, data access, migrations |
| RabbitMQ 4 (Spring AMQP) | Events for Notifications and Reconciliation |
| springdoc-openapi 3 | OpenAPI documentation and Swagger UI |
| JUnit 5, Mockito, JaCoCo | Tests and coverage (70% gate on domain logic) |
| Checkstyle | Code style (0 violations required) |
| Docker, Docker Compose | Containers for the app, database and broker |
| GitHub Actions | CI on every push, CD to the team laptop |

## 4. Architecture

PayLink is a **layered modular monolith** (`docs/architecture.md`). Each module is a package
`com.paylink.<module>` with `domain`, `application`, `infrastructure` and `api` layers, and modules
talk through ports (interfaces) implemented by adapters.

| Module | Packages | Owner |
| --- | --- | --- |
| Accounts, wallet, ledger, audit | `accounts`, `audit` | Member 1 |
| Payments, fees, fraud, settings | `payments`, `fees`, `fraud`, `settings` | Member 2 |
| Biller catalog and integrations, mock billers | `billers` | Member 3 |
| Notifications, reconciliation, API docs, DevOps | `notifications`, `reconciliation`, `apidocs` | Member 4 |

As planned in Phase 1, Notifications and Reconciliation moved to **events through RabbitMQ**:
a payment status change is published to the `paylink.events` exchange and the Notifications module
sends the SMS and push messages; an uploaded settlement file is reconciled by a listener.
Without Docker (and in the tests) the same events are delivered by a direct method call
(`paylink.events.mode=direct`).

## 5. Running the tests

With Java 21 installed:

```powershell
.\mvnw.cmd clean verify          # Windows: build, Checkstyle, unit tests, coverage report and 70% gate
./mvnw clean verify               # Linux / macOS
```

The coverage report is written to `target/site/jacoco/index.html`.

Integration tests (`*IT`) need a PostgreSQL database called `paylink_test`:

```powershell
$env:PAYLINK_TEST_DB_URL = "jdbc:postgresql://localhost:5432/paylink_test"
$env:PAYLINK_TEST_DB_USERNAME = "paylink_test"
$env:PAYLINK_TEST_DB_PASSWORD = "paylink_test"
.\mvnw.cmd clean test "-Dtest=*IT"
```

## 6. CI/CD

- **CI** (`.github/workflows/ci.yml`, every push and pull request): build, Checkstyle, unit tests,
  JaCoCo report and 70% domain-coverage gate, all `*IT` tests against a PostgreSQL 17 service
  container, compose check and Docker image build. Reports are uploaded as run artifacts.
- **CD** (`.github/workflows/cd.yml`, push to `main`): deploys the full stack to the team laptop
  through a self-hosted runner, checks `/actuator/health`, and rolls back to the previous image
  automatically if the new version is not healthy.

Details, runner set-up and manual rollback: `docs/member4_Docs/deployment-and-rollback.md`.

## 7. Documentation

Everything is in `docs/`: requirements, UML, ERD (`docs/design/database-erd.mmd`), architecture,
ADRs (`docs/adr/`), pattern notes and prompt logs (per member in `docs/member*_Docs/`).

## 8. Team

| Member | Phase 2 responsibility |
|---|---|
| Member 1 | Accounts, wallet, ledger and audit |
| Member 2 (Sandra) | Payments, fees, fraud checks and settings |
| Member 3 (Menna) | Biller catalog, biller integrations and mock billers |
| Member 4 (Youssef) | Notifications, reconciliation, RabbitMQ, OpenAPI, Docker, CI/CD and integration testing |
