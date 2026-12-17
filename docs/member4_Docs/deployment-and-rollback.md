# Deployment (CD) and rollback - Member 4

## What is deployed and where

The whole stack runs with Docker Compose on the team laptop (Windows, Docker Desktop):

| Container | Image | Port |
| --- | --- | --- |
| paylink-app | paylink-app:latest (built from this repository) | 8080 |
| paylink-db | postgres:17 | 5432 |
| paylink-rabbitmq | rabbitmq:4-management | 5672, 15672 (web page) |

The mock billers (ElectroCo, AquaCo, TopUpNet) run inside the app under `/mock/**` (Member 3).
We kept them there on purpose: one image, one set of background jobs, and the demo works offline.

## The pipeline

1. **CI** (`.github/workflows/ci.yml`) runs on every push and pull request: build, Checkstyle,
   unit tests, JaCoCo (fails below 70% line coverage on `com.paylink.*.domain`), all `*IT` tests
   on a PostgreSQL 17 service container, compose check and Docker image build.
2. **CD** (`.github/workflows/cd.yml`) runs on a push to `main` (and on a `deploy-*` tag for a test).
   `main` only receives reviewed pull requests whose CI is green. It runs on the laptop through a
   GitHub **self-hosted runner** and:
   1. tags the image that is running now as `paylink-app:previous`,
   2. builds the new image `paylink-app:latest` (also tagged with the commit id),
   3. runs `docker compose up -d`,
   4. calls `http://localhost:8080/actuator/health` every 5 seconds for up to 3 minutes,
   5. if it never says `UP`, **rolls back automatically**: puts `paylink-app:previous` back as
      `latest`, restarts the app container, checks health again, and marks the run as failed.

The database and RabbitMQ keep their data between deployments (Docker volumes).

## One-time set-up of the self-hosted runner (team laptop)

1. GitHub repository -> **Settings -> Actions -> Runners -> New self-hosted runner -> Windows x64**.
2. In PowerShell, run the commands GitHub shows (download, then `./config.cmd --url ... --token ...`).
   Accept the default name and labels (`self-hosted`, `Windows`, `X64`).
3. Start it with `./run.cmd` in that folder and keep the window open during deployments.
   (Running it from your own user account lets it use Docker Desktop.)
4. Docker Desktop must be running (`docker version` shows a Server part).

If the laptop is off, the deployment waits in the queue until the runner is online again.

## Test a deployment without merging to main

```powershell
git tag deploy-test-1
git push origin deploy-test-1
```

Watch it under **Actions -> PayLink CD**.

## Manual rollback

If a deployed version is wrong but healthy (so the automatic rollback did not run):

```powershell
docker images paylink-app
docker tag paylink-app:previous paylink-app:latest
docker compose up -d --no-build app
curl.exe http://localhost:8080/actuator/health
```

To go back to an older commit instead, use its tag from `docker images paylink-app`:

```powershell
docker tag paylink-app:<commit-id> paylink-app:latest
docker compose up -d --no-build app
```

Then fix the problem on a branch, open a pull request, and merge it to `main`; the pipeline deploys
the fixed version.

## Useful commands

| Task | Command |
| --- | --- |
| See the containers | `docker compose ps` |
| App log | `docker compose logs app --tail 80` |
| Stop everything (data is kept) | `docker compose down` |
| API documentation | http://localhost:8080/swagger-ui.html |
| RabbitMQ queues | http://localhost:15672 (paylink / paylink123, demo only) |
