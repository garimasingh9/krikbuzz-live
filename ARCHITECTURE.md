# Architecture

Krikbuzz Live is a simulated cricket application. PostgreSQL is the authoritative store, Redis distributes notifications and handles chat rate limits, and the React client uses REST and native WebSockets.

```mermaid
flowchart LR
  Client[React and Vite] -->|REST and WebSocket| API[Spring Boot API]
  Simulator[Deterministic simulator] --> API
  API -->|transaction| DB[(PostgreSQL)]
  DB -->|outbox polling| Publisher[Outbox publisher]
  Publisher -->|pub/sub| Redis[(Redis)]
  Redis -->|events| API
  API -->|ordered replay and live events| Client
  Worker[Optional commentary worker] --> DB
  Worker -. optional, disabled by default .-> Gemini[Gemini API]
```

## Data and transactions

Flyway migrations define `users`, `matches`, `balls`, `predictions`, `chat_messages`, `outbox_events` and commentary job/usage tables. A match has many deliveries, predictions and chat messages; a prediction belongs to a user and is scoped by match, cycle, innings and over. The match row lock serializes a delivery or prediction submission. A delivery, updated match score and outbox event are committed together. Historical player attribution is incomplete and is reported rather than invented.

## WebSockets and replay

Clients connect to `/ws?matchId=demo&since=LAST_SEQ`. The ball sequence increases per match across cycles. The server replays committed history, coordinates replay with buffered live notifications and checks for gaps; Redis carries published outbox events. Per-session bounded queues and reconciliation help with slow clients and missed notifications. Retries can produce duplicates, so sequence-aware consumers must tolerate them. Multi-instance failure recovery and ownership fencing need more testing.

`/api/live` is process liveness and is intended for the Render platform check after rollout; `/api/health` checks PostgreSQL and Redis readiness and returns 503 if either is unavailable. The blueprint retains `/api/health` during transition because older deployments do not expose `/api/live`. Once the new deployment is live, update the existing Render health-check path to `/api/live` to avoid restarting a healthy process solely because a dependency is temporarily down. Readiness logs only dependency state transitions and does not print credentials or exception details.

## Predictions and security

The server accepts a prediction for the next over, checks recorded deliveries under the match lock and enforces uniqueness in the database. Settlement sums recorded over runs including extras and awards 10 points for the exact bucket, 3 for an adjacent bucket and 0 otherwise; settlement and leaderboard event writes share the transaction. JWT authentication and server-side roles protect fan operations and admin simulation. Public match reads and the native WebSocket contract remain accessible. CORS uses explicit configured origins. Credentials belong in platform secret stores, not frontend bundles or Git.

## AI and scaling

The committed provider is optional and external requests are disabled in the supplied Compose configuration. A background commentary worker has quotas and deterministic fallback; it currently requests repetition of a constrained phrase. Ask Match handles a limited set of questions from stored match fields, and optional moderation would transmit chat text to the provider. Genuine Gemini generation, AI innings highlights, provider quota behavior and privacy controls are not verified for production. [README](README.md#submission-status-and-ai-usage) records actual test and usage evidence.

At 100,000 concurrent fans, likely bottlenecks include connection and fan-out capacity, egress bandwidth and replay/database load; no such scale test has been performed. Load testing, distributed simulator fencing, database and Redis capacity planning, durable recovery, observability and horizontally scaled socket gateways would be needed before claiming that scale. Render's free tier can sleep, so it cannot guarantee continuous availability.
