# Final implementation sprint: partial results

- `RUN_POSTGRES_TESTS=true RUN_REDIS_TESTS=true .\mvnw.cmd -B test`: 14 tests passed, 0 failed, 0 skipped. Tests include the isolated PostgreSQL settlement test, Redis rate limiter, and an in-process assertion that a chat event does not advance the ball cursor.
- Restarted the PostgreSQL-backed backend with chat and leaderboard event source changes. A uniquely named development test user sent one chat message; POST returned 200 and two independent local native WebSocket clients received that message. The test user and chat message were left in the development database.
- Chat messages are inserted and enqueued in one transaction. Settlement enqueues a leaderboard snapshot when at least one prediction settles. Redis subscriber forwards chat and leaderboard events; non-ball events do not advance ball sequence. Leaderboard event delivery has not been tested end-to-end.
- The isolated PostgreSQL container was stopped and its disposable data removed. Prediction/ball concurrency, concurrent settlement, full ball rollback, two-minute 50-client test, AI services, frontend integration and simulator fencing remain unimplemented or unverified.
- Redis Pub/Sub and outbox can duplicate notifications; no chat event deduplication has been verified. Current deterministic moderation is not AI moderation. No real AI provider request was made.
