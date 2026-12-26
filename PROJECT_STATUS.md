# Project status

This is an incomplete development baseline, not a submission-ready system. Statuses describe evidence from the checked-in source; a source file alone is not proof of working behavior.

Cloud preparation: Neon pooled connectivity was verified over TLS. Render CLI and Vercel dashboard access are authenticated. The current commit is pushed to `main`, and a free Singapore Render blueprint exists, but its first sync is paused until database, Redis and CORS values are configured. Upstash OAuth is authorized and its Redis console CLI returned `PONG`; application connectivity remains unverified. No service or public application has been deployed. See `PROGRESS.md` for details.

Latest continuation: the public landing and authenticated dashboard are implemented, with component-level authentication tests. A recorded-delivery innings summary is available; player-level statistics are not yet recorded. A local 120-second 50-client run observed complete ordered delivery of 48 committed events, and a separate single-client reconnect test succeeded. The run does not prove commit-to-client latency or reconnect under load. A real synthetic prediction settled and produced a leaderboard event. Isolated PostgreSQL tests verified concurrent duplicate prediction handling, serialized settlement, and rollback of a delivery transaction. See `docs/test-results/final-functional-continuation.md` for limitations and retained synthetic records.

| Feature | Status | Evidence and remaining work |
| --- | --- | --- |
| Frontend production bundle | VERIFIED WORKING | `npm run build` passes TypeScript and Vite; this does not verify browser behavior. |
| Health and match reads | IMPLEMENTED BUT UNVERIFIED | `MatchController`; no black-box contract tests. |
| Signup, login and roles | PARTIALLY IMPLEMENTED | JWT, BCrypt and role checks exist; no integration tests or usable frontend authentication. |
| Simulator | PARTIALLY IMPLEMENTED | `MatchService` emits persisted balls; innings, players, restart persistence and transactional ownership are incomplete. |
| WebSocket replay | PARTIALLY IMPLEMENTED | Captured high-water and bounded keyset pages, per-session ordering and match-level reconciliation implemented; unit and single-client smoke tests passed, distributed and outage verification remains. |
| Predictions and leaderboard | PARTIALLY IMPLEMENTED | Transactional submission and settlement exist; frontend integration and concurrency need end-to-end verification. |
| Chat | PARTIALLY IMPLEMENTED | Redis limiter and outbox broadcast exist; frontend changes need end-to-end verification and AI moderation is opt-in. |
| Grounded answers | PARTIALLY IMPLEMENTED | A few deterministic answers; player statistics and AI integration are absent. |
| AI commentary and summaries | PARTIALLY IMPLEMENTED | Persistent capped commentary worker and one Gemini socket update were observed in the preceding interrupted turn; summaries and reliable nonblocking/load verification remain missing. |
| Redis horizontal scaling | PARTIALLY IMPLEMENTED | Outbox and Redis ball routing have one local smoke test; no safe ordering, simulator ownership, failure recovery or multi-instance verification. |
| PWA and notifications | MISSING | No service worker, IndexedDB cache or push implementation. |
| Voice input | IMPLEMENTED BUT UNVERIFIED | Browser speech recognition is used in `frontend/src/main.tsx`. |
| 50-client performance | MISSING | Existing k6 script does not establish completeness, replay correctness or latency. |
| Deployment | BLOCKED BY EXTERNAL REQUIREMENT | No public deployment has been authorized or verified. |

An empty local Git repository has been initialized; there is no history yet. A Gemini provider exists and a limited real response was observed, but the application remains incomplete. Do not use this application in production until security and reliability gaps are resolved. See `PROGRESS.md` for the latest evidence.

PostgreSQL update: the local `krikbuzz_live` database connected successfully, V1 migration and Hibernate validation passed, and the health, demo match and stored balls were verified. Full schema, restart persistence and PostgreSQL integration tests remain incomplete.
