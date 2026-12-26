# Krikbuzz Live

A mobile-first real-time cricket demo match centre. The backend streams a continuously simulated T20 game, keeps an ordered delivery log for reconnect replay, provides JWT-protected fan actions, moderated chat, predictions, and grounded match questions. The frontend is an accessible responsive live dashboard.

## Run locally

PostgreSQL must be running and the `krikbuzz_live` database must already exist. Start Redis using `docker compose up -d redis`; the port binds only to localhost. Start the backend with the local password prompt (or set `DB_PASSWORD` in the process environment):

```powershell
cd backend; .\run-local.ps1
```

In a separate terminal at the workspace root, run `cd frontend; npm install; npm run dev`. `DB_URL` and `DB_USERNAME` override the local PostgreSQL defaults; `DATABASE_URL`, `DATABASE_USERNAME`, and `DATABASE_PASSWORD` remain supported for Compose. Flyway owns schema migrations; Hibernate validates instead of creating tables. Never commit credentials.

Open `http://localhost:5174`. The public landing page links to `/login` and `/signup`; the protected dashboard is at `/dashboard`. Authentication is kept in session storage for the current browser tab and is checked with the backend on refresh. Vite proxies `/api` and `/ws` to port 8080 in development. The backend API and native WebSocket remain publicly accessible according to their existing contracts; the frontend route guard does not replace server-side authorization.

For a production frontend, configure the web server to serve `index.html` for frontend routes such as `/login`, `/signup` and `/dashboard`, while routing `/api` and `/ws` to the backend. Set `VITE_API_URL` at build time if the backend is on a different origin. Backend health is `/api/health`, and its native WebSocket is `ws://localhost:8080/ws?matchId=demo&since=0` locally.

The demo simulator records fictional player attribution for newly started innings. `GET /api/matches/demo/scorecard?innings=1` returns batting and bowling figures and counts older deliveries without player attribution. Historical players are not inferred or backfilled. The scorecard represents the current match cycle; team totals for its innings are available at `/api/matches/demo/innings-summary`. The simulator is enabled by default and writes to the configured database; integration tests disable it and use separate PostgreSQL and Redis instances.

For an isolated local regression run, start disposable PostgreSQL on `127.0.0.1:55432` with database `krikbuzz_test`, user `postgres` and password `local-test-only`, and disposable Redis on `127.0.0.1:56379`. Then set `RUN_POSTGRES_TESTS=true` and `RUN_REDIS_TESTS=true` before `mvn test`. The test-only Spring context uses a separate Redis channel prefix. Never point these tests at application data.

For the production-shaped stack, copy `.env.example` to `.env`, set a strong JWT secret, then run `docker compose up --build`.

## Design

```mermaid
flowchart LR
 UI[React PWA] -->|REST / native WS| API[Spring Boot]
 API --> DB[(PostgreSQL / H2 dev)]
 API --> R[Redis Pub/Sub]
 SIM[Deterministic simulator] --> API
```

PostgreSQL is the source of truth: clients reconnect with their last ball sequence and receive the complete ordered log. Redis is reserved for cross-node notification and rate limiting in the production topology; its loss must not discard committed balls.

See `docs/` for architecture, API, security, deployment, scaling and walkthrough notes. No load-test numbers are claimed: `tests/load/ws-50.js` is provided for execution against a running environment.
