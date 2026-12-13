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

Each payment also does one `GET /api/csrf` first, so the app really serves 200 requests per
second. The ElectroCo mock answers in 100-500 ms (Member 3's default).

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
     grafana/k6 run -
   ```
4. From the summary, copy into `quality-analysis.md`: `iterations` (payments started, per
   second), `payments_completed`, `payment_completed_rate`, `payment_request_ms` (avg, p(95)),
   `http_req_failed`, and `dropped_iterations` (payments k6 could not start in time).

## Result

| Date | Machine | Payments started | Completed | Completed rate | p95 payment time | Dropped |
| --- | --- | --- | --- | --- | --- | --- |
| _to fill in_ | team laptop, Docker Desktop | | | | | |
