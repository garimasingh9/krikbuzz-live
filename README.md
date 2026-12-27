# Krikbuzz Live

A simulated cricket match centre with a public landing page and an authenticated React dashboard. A Spring Boot service persists deliveries, publishes updates through Redis and serves ordered native WebSocket replay. The demo is fictional and is not a production cricket data feed.

Live preview: [frontend](https://krikbuzz-live-black-theta.vercel.app/) · [backend health](https://krikbuzz-live-api-7nsm.onrender.com/api/health). The free backend may sleep when idle; see [Render's free-service documentation](https://render.com/docs/free).

## What has been verified

- Local API journeys covered signup, login, two-client chat, chat rate limiting, prediction submission and settlement, and a matching leaderboard event. The test accounts and records were retained in the development database.
- A local 120-second test kept 50 WebSocket clients connected. Each received the independently read range of 48 committed deliveries with no observed gaps, duplicates or ordering errors. Event-timestamp-to-receipt p50/p95/p99/max was 145/266/271/271 ms. This is **not** a commit-to-receipt measurement or a production benchmark. See [test evidence](docs/test-results/final-functional-continuation.md).
- A later local run observed a separate reconnecting client recover three missed deliveries while 50 other clients stayed connected; replay-to-live transition was not established in that run. On the updated simulator, the local scorecard returned player-attributed second-innings data.
- A public 120-second run delivered all 48 independently checked committed events to 50 clients, with no observed gaps, duplicates or ordering errors; an additional reconnecting client recovered four missed events and reached the next live sequence. Event-timestamp-to-receipt p50/p95/p99/max was 133/392/1,377/1,585 ms. This is not commit-to-receipt latency, and the one-second target is not established. See [public test evidence](docs/test-results/public-submission-audit.md).
- Frontend component tests cover route protection and session behavior using mocked HTTP/WebSockets. A synthetic public browser journey covered signup, login, logout, live dashboard, bowling scorecard, Ask Match and prediction submission. Mobile, accessibility and the remaining browser journeys are unverified. There are no verified application screenshots in this repository; [manual verification steps](docs/manual-browser-verification.md) explain how to capture genuine screenshots without private data.

The [evaluation report](FINAL_EVALUATION_REPORT.md) lists remaining mandatory and deployment blockers. AI requests are disabled in the supplied Compose configuration; existing moderation is not authorized to transmit user chat to an external model under the current project restrictions.

## Architecture

```mermaid
flowchart LR
  UI[React / Vite] -->|REST and native WebSocket| API[Spring Boot]
  API --> PG[(PostgreSQL)]
  API --> Redis[(Redis notifications and rate limits)]
  SIM[Deterministic demo simulator] --> API
```

PostgreSQL stores the match, delivery snapshots, predictions and outbox. WebSocket clients request replay from a sequence cursor. Redis distributes notifications; the match-level replay path reads committed history. Multi-instance simulator ownership and outage recovery are not yet verified.

## Local development

Use Java 21, Node.js 22, PostgreSQL and Redis. The existing `krikbuzz_live` database must already exist. Start Redis with `docker compose up -d redis`, then start the backend using the interactive PostgreSQL password prompt:

```powershell
cd backend
$env:AI_EXTERNAL_REQUESTS_ENABLED='false'
$env:AI_COMMENTARY_ENABLED='false'
$env:AI_MODERATION_ENABLED='false'
.\run-local.ps1
```

In another terminal, run `cd frontend; npm ci; npm run dev` and open `http://localhost:5174/`. Vite proxies `/api` and `/ws` to the backend. Public routes are `/`, `/login` and `/signup`; `/dashboard` requires a verified session. JWT and user details are kept in the current tab's session storage. Public match REST and WebSocket contracts remain public; frontend route protection does not replace backend authorization.

`GET /api/health` reports health. `GET /api/matches/demo/scorecard?innings=1` returns current-cycle player statistics and the number of historical deliveries without attribution. `GET /api/matches/demo/innings-summary` returns recorded team totals. No player data is invented for older balls.

## Container deployment preparation

Copy `.env.example` to an ignored `.env`, set a unique PostgreSQL password of at least 16 characters, a random JWT secret of at least 32 bytes, and explicit `CORS_ORIGINS`. For example, a local origin can be `http://localhost:5173`; public origins must use HTTPS. Set secrets through the deployment platform's secret store, not a committed file. Then run `docker compose up --build`. The production profile rejects missing or recognizable development credentials and invalid origins. Credential validation is a guard, not a substitute for generating strong random secrets.

The frontend Nginx container serves SPA routes and proxies `/api` and `/ws` to the backend. Both published application ports bind to loopback by default. Public deployment requires an HTTPS reverse proxy or ingress, its exact origin in `CORS_ORIGINS`, secret management, database backups, monitoring and a security review. The stack does not provision TLS. An optional `VITE_API_URL` build argument supports a separately hosted API; it must be a public origin, never a credential.

## Verification

CI runs backend tests with disposable PostgreSQL and Redis services on ports 55432 and 56379, plus `npm ci`, frontend tests and the TypeScript/Vite build. The integration test simulator is disabled and uses an isolated Redis namespace. For local integration tests, provide the same disposable services, set `RUN_POSTGRES_TESTS=true` and `RUN_REDIS_TESTS=true`, then run `cd backend; mvn test`; never point these tests at application data.

`node tests/load/ws-50.mjs` runs the local 50-client, two-minute probe and a separate reconnecting client. Its latency uses event timestamps and must not be described as commit latency. `node scripts/scan-git-history.mjs` performs a best-effort pattern scan of reachable Git history without printing matched values; it is not a substitute for a specialist scanner or credential rotation.

### AI development status

The AI integration is experimental and disabled by default. `GEMINI_MODEL=gemini-3.5-flash-lite`; the shared Redis request limiter defaults to zero requests and reserves interactive capacity. Commentary jobs are processed in batches on a background executor and only accept constrained, non-factual model reactions alongside recorded delivery outcomes. Supported Ask Match questions use recorded answers; a model response is accepted only when its words and numbers remain in the original order. Moderation sends chat text to the provider when enabled and requires an explicit privacy decision. Redis outage fails closed. Limits require a persistent, non-evicting Redis instance; other clients using the same Google project are not counted. Token usage and quota behavior have not been verified against the provider. AI innings highlights and a controlled live test harness are not implemented. Keep all AI flags disabled pending integration tests, privacy review, a controlled test and approval. No live requests were made during this change.
