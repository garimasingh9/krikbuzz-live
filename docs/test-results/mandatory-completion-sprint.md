# Mandatory completion sprint: partial evidence

- `RUN_REDIS_TESTS=true .\mvnw.cmd -B test`: 12 tests passed, 0 failed, 0 skipped. The settlement test verifies bucket boundaries and scoring as pure Java; it does not verify transactional settlement or idempotence against PostgreSQL.
- Restarted a single PostgreSQL-backed backend. Flyway history reports V1 through V4 successful. `GET /api/health` returned `{"status":"ok"}` and the demo match endpoint returned sequence 1338. Redis `PING` returned `PONG`.
- V4 adds actual over runs, actual bucket and scoring time to predictions. Settlement is invoked within the match-locked delivery transaction on over completion or an incomplete final over. It sums all recorded `runs` and conditionally updates only OPEN rows. This is source-level implementation; concurrency, rollback and restart idempotence remain unverified.
- No leaderboard event, chat broadcast, AI provider, AI commentary, AI moderation, innings summary, frontend feature completion, database integration test or 2-minute 50-client test was executed in this sprint.
- Neither Gemini nor Groq key was present in the inspected process environment. No real provider test ran.
