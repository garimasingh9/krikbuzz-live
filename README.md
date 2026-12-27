# Krikbuzz Live

A simulated cricket match centre with a public landing page and an authenticated React dashboard. A Spring Boot service persists deliveries, publishes updates through Redis and serves ordered native WebSocket replay. The demo is fictional and is not a production cricket data feed.

Live preview: [frontend](https://krikbuzz-live-black-theta.vercel.app/) · [backend health](https://krikbuzz-live-api-7nsm.onrender.com/api/health). The free backend may sleep when idle; see [Render's free-service documentation](https://render.com/docs/free).

## What has been verified

- Local API journeys covered signup, login, two-client chat, chat rate limiting, prediction submission and settlement, and a matching leaderboard event. The test accounts and records were retained in the development database.
- A local 120-second test kept 50 WebSocket clients connected. Each received the independently read range of 48 committed deliveries with no observed gaps, duplicates or ordering errors. Event-timestamp-to-receipt p50/p95/p99/max was 145/266/271/271 ms. This is **not** a commit-to-receipt measurement or a production benchmark. See [test evidence](docs/test-results/final-functional-continuation.md).
- A later local run observed a separate reconnecting client recover three missed deliveries while 50 other clients stayed connected; replay-to-live transition was not established in that run. On the updated simulator, the local scorecard returned player-attributed second-innings data.
- A public 120-second run delivered all 48 independently checked committed events to 50 clients, with no observed gaps, duplicates or ordering errors; an additional reconnecting client recovered four missed events and reached the next live sequence. Event-timestamp-to-receipt p50/p95/p99/max was 133/392/1,377/1,585 ms. This is not commit-to-receipt latency, and the one-second target is not established. See [public test evidence](docs/test-results/public-submission-audit.md).
- Frontend component tests cover route protection and session behavior using mocked HTTP/WebSockets. A synthetic public browser journey covered signup, login, logout, live dashboard, bowling scorecard, Ask Match and prediction submission. Mobile, accessibility and the remaining browser journeys are unverified. There are no verified application screenshots in this repository; [manual verification steps](docs/manual-browser-verification.md) explain how to capture genuine screenshots without private data.

See [architecture and limitations](ARCHITECTURE.md) for the system design and remaining blockers. AI requests are disabled in the supplied Compose configuration; do not transmit real fan chat to an external model without an explicit privacy decision.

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

`GET /api/live` reports process liveness. `GET /api/health` returns `{"status":"ok"}` only when PostgreSQL and Redis respond; otherwise it returns HTTP 503. Render uses `/api/live` so a dependency outage does not cause an automatic restart loop. `GET /api/matches/demo/scorecard?innings=1` returns current-cycle player statistics and the number of historical deliveries without attribution. `GET /api/matches/demo/innings-summary` returns recorded team totals. No player data is invented for older balls.

Login and signup check server readiness with bounded, cancellable retries when the service may be waking. They never automatically replay an authentication POST after an uncertain failure; a signup may have completed even if its response was lost, so try logging in before submitting again. A disconnected live scoreboard is marked potentially stale and offers a manual reconnect.

On 27 December 2026, the reliability snapshot passed 21 frontend tests and 16 targeted backend tests, including isolated PostgreSQL/Redis readiness failures and prediction settlement. A public reconnect probe replayed four missed deliveries before the next live event. The deployed readiness and liveness endpoints both returned HTTP 200, and CORS preflight accepted the configured frontend origin. Render logs showed startup durations of 134.196 and 134.695 seconds after the update, compared with 135.499 seconds in an earlier log; startup below 60 seconds has not been achieved. The cause of every reported 502 was not established. Free-tier inactivity spin-down remains a platform limitation; no keep-alive traffic is used.

## Container deployment preparation

Copy `.env.example` to an ignored `.env`, set a unique PostgreSQL password of at least 16 characters, a random JWT secret of at least 32 bytes, and explicit `CORS_ORIGINS`. For example, a local origin can be `http://localhost:5173`; public origins must use HTTPS. Set secrets through the deployment platform's secret store, not a committed file. Then run `docker compose up --build`. The production profile rejects missing or recognizable development credentials and invalid origins. Credential validation is a guard, not a substitute for generating strong random secrets.

The frontend Nginx container serves SPA routes and proxies `/api` and `/ws` to the backend. Both published application ports bind to loopback by default. Public deployment requires an HTTPS reverse proxy or ingress, its exact origin in `CORS_ORIGINS`, secret management, database backups, monitoring and a security review. The stack does not provision TLS. An optional `VITE_API_URL` build argument supports a separately hosted API; it must be a public origin, never a credential.

## Verification

CI runs backend tests with disposable PostgreSQL and Redis services on ports 55432 and 56379, plus `npm ci`, frontend tests and the TypeScript/Vite build. The integration test simulator is disabled and uses an isolated Redis namespace. For local integration tests, provide the same disposable services, set `RUN_POSTGRES_TESTS=true` and `RUN_REDIS_TESTS=true`, then run `cd backend; mvn test`; never point these tests at application data.

`node tests/load/ws-50.mjs` runs the local 50-client, two-minute probe and a separate reconnecting client. Its latency uses event timestamps and must not be described as commit latency. `node scripts/scan-git-history.mjs` performs a best-effort pattern scan of reachable Git history without printing matched values; it is not a substitute for a specialist scanner or credential rotation.

## Submission status and AI usage

- **Authentication and predictions:** Public synthetic signup/login and prediction history were observed; a duplicate prediction returned HTTP 409. A later leaderboard read showed the synthetic fan with 3 points, but the corresponding over, settlement correctness, live leaderboard event and reward animation were not independently verified. Test records remain in the production database. Create your own synthetic account through signup for further testing; no shared credentials are provided.
- **Latest public realtime probe:** On 27 December 2026, 50 clients stayed connected for 120 seconds and received 49 independently checked committed deliveries with no observed missing, duplicate or out-of-order events. Another client replayed four missed events before receiving the next live event. Raw event-timestamp-to-receipt p50/p95/p99/max was -320/486/4,749/6,045 ms; negative p50 indicates clock skew. These figures are not commit-to-receipt measurements and do not establish the one-second target.
- **Tests:** The 27 December isolated PostgreSQL/Redis backend run passed 35 tests with no skips. A separate Redis quota test and a separate first-delivery transaction-race test each passed for the local AI continuation. Frontend tests passed 15 and the production build passed. The public landing page was checked at a 390px viewport; the authenticated mobile dashboard remains unverified.
- **AI usage and limits:** The committed implementation has an optional Gemini provider, a background commentary worker with deterministic fallback, deterministic allowlisted Ask Match and optional moderation. The worker currently asks the model to repeat an allowed factual phrase; this is not proof of genuinely generated commentary. Commentary quotas do not cover moderation. AI-generated innings highlights, real-provider connectivity, model availability and a project-wide quota are not verified in the deployed code. No Gemini requests were made by the recorded 27 December verification; other project usage is unknown. The owner reported a free-tier model allowance of 15 requests/minute and 500 requests/day, but active provider quota and billing should be confirmed in Google AI Studio. Keep external AI and moderation disabled pending controlled verification and privacy review.
- **Remaining limitations:** Full public prediction settlement and chat moderation, genuine AI highlights, authenticated mobile accessibility, exact commit-to-client latency, simulator fencing and multi-instance failover remain unverified. Historical deliveries may lack player attribution. Free Render services may sleep and do not provide an uptime guarantee through any specific date. See [architecture](ARCHITECTURE.md) and [public test evidence](docs/test-results/public-submission-audit.md).
