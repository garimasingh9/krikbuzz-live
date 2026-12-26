# Requirements checklist

| Area | Status | Implementation / verification |
|---|---|---|
| M1 auth and roles | Source implemented; unverified | `AuthController`, `JwtService`, `SecurityConfig` |
| M2 simulator / scoring | Partial | PostgreSQL stored demo balls 1–11; one overs/run-rate unit test passed. Innings, restart, concurrency and full rules remain unverified. |
| M3 WebSocket and replay | Partial | Captured high-water, paginated replay and match reconciliation implemented; five session unit tests and one local replay smoke test passed. Database concurrency, multi-instance, outage and load tests remain. |
| M4 predictions | Partial | Isolated PostgreSQL test covers scoring, rollback and repeat settlement. Leaderboard events implemented but not end-to-end verified; concurrency and full ball transaction remain unverified. |
| M5 moderated chat | Partial | One real chat message reached two local WebSocket clients. Distributed behavior, duplicate handling and AI moderation remain unverified or missing. |
| M6 commentary / grounded ask | Partial | `gemini-flash-lite-latest` returned one real response, but provider is not wired to product features. Deterministic Ask Match handles a few score intents and refuses unsupported requests. |
| G1 horizontal design | Partial | Redis chat limiter verified; outbox and Redis ball delivery smoke-tested on one instance. Coordination, replay safety and multi-instance testing remain missing. |
| G2 innings summaries | Not completed | — |
| M7 responsive accessibility | Source implemented; browser unverified | `frontend/src/main.tsx`, `index.css` |
| Bonus PWA / voice | Voice source implemented; PWA not completed | `frontend/src/main.tsx` |

Verification results are updated in `docs/TESTING.md` after test execution.
