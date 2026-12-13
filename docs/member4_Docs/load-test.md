# Load test: 100 payments per second for 1 minute (brief 3.3)

Tool: [k6](https://k6.io), run from its Docker image, so nothing is installed.
Script: `loadtest/payments.js`.

What it does:
1. **setup:** an ADMIN raises `velocity.max_payments` (the fraud rule allows 5 payments per
   customer per minute) through Member 2's settings API, then 50 test customers register and top
   up 5,000 EGP each with the simulated card.
2. **test:** k6 starts **100 payments every second for 60 seconds** (6,000 in total): ElectroCo
   electricity bill, 10 EGP, meter `12345678901` (known by the ElectroCo mock), each with its own
   `Idempotency-Key`. A payment counts as OK when the answer is 2xx with status `COMPLETED`.
3. **teardown:** `velocity.max_payments` is set back to 5.

Each payment also does one `GET /api/csrf` first (without the password), so the app really
serves 200 requests per second. The ElectroCo mock answers in 100-500 ms (Member 3's default).

## How to run

1. Start the stack (with the latest `docker-compose.yml`):
   ```powershell
   docker compose up -d
   curl.exe http://localhost:8080/actuator/health
   ```
2. Create an admin once (see README, "Demo accounts"): register `01000000001` / `DemoPass123`,
   then `docker exec paylink-db psql -U paylink -d paylink -c "UPDATE users SET role = 'ADMIN' WHERE phone = '01000000001'"`.
3. Run k6 inside the compose network (`app` is the app's service name):
   ```powershell
   Get-Content loadtest\payments.js | docker run --rm -i --network paylink_default `
     -e BASE_URL=http://app:8080 -e ADMIN_PHONE=01000000001 -e ADMIN_PASSWORD=DemoPass123 `
     -e RATE=100 grafana/k6 run -
   ```
   `RATE` = payments started per second (default 100); `CUSTOMERS` = test customers (default 100).
4. From the summary, copy into `quality-analysis.md`: `iterations` (payments started, per
   second), `payments_completed`, `payment_completed_rate`, `payment_request_ms` (avg, p(95)),
   `http_req_failed`, and `dropped_iterations` (payments k6 could not start in time).

## Results

| Run | Date | Setup | Rate asked | Payments started | Completed (per s) | Completed rate | Median / p95 payment time | Dropped |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 1 | 13 Dec 2026 | 50 customers, 10 DB connections, CSRF call with password | 100/s | 358 | 67 (0.5/s) | 22.5% | 30 s / 60 s | 5,418 |
| 2 | 13 Dec 2026 | 100 customers, 30 DB connections, CSRF call without password | 100/s | 612 | 198 (about 3.3/s) | 51.7% | 38 s / 60 s | 5,229 |
| 3 | 13 Dec 2026 | same as run 2 | 20/s | 1,201 | 1,201 (20/s) | 100% | 388 ms / 575 ms | 0 |

### What run 1 showed (bottlenecks)

1. **BCrypt on every request.** HTTP Basic sends the password with every call and sessions are
   stateless, so every request runs a BCrypt check (slow on purpose). The first script also logged
   in on `/api/csrf`, so two checks per payment: too much CPU for a laptop at 100 payments/s.
2. **10 database connections** (Spring Boot default), each held for the whole request
   (open-session-in-view is on), also while the payment waits 100-500 ms for ElectroCo. Other
   requests waited until the pool's 30 s timeout: the median of exactly 30 s.
3. **Mock billers in the same app.** A payment calls the ElectroCo mock over HTTP on the same
   server; when all server threads wait for connections, the mock cannot answer either.

### Conclusion

- At **20 payments per second** the system is fine: every payment completed, p95 575 ms, no errors.
  Most of that time is the ElectroCo mock's own 100-500 ms answer time.
- At **100 per second** it is overloaded even after the changes (run 2 is better than run 1 but
  still far from the target): requests queue for database connections and server threads.
- So the capacity on the team laptop is **between 20 and 100 payments/s**; the brief's target of
  100/s is **not met**. (Completed per second for runs 1 and 2 is completed payments / 60 s.)

Changes for run 2 (test and deployment settings only): CSRF token fetched without the password,
100 customers, pool size 30 in `docker-compose.yml`. Not changed (team decision, other members'
code): HTTP Basic + BCrypt on every call, open-session-in-view.
