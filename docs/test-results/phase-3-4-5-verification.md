# Phases 3, 4 and 5: partial verification

## Actual results

- `RUN_REDIS_TESTS=true .\mvnw.cmd -B test`: 11 tests passed, 0 failed, 0 skipped. The two prediction tests use Mockito; they do not verify database concurrency.
- A 15-second single-instance local WebSocket smoke test opened 50 connections. Using the range from the initial match sequence to the minimum last sequence observed across clients, six sequences per client were expected and 300 deliveries were observed: 0 missing, 0 duplicates and 0 out of order. The measured timestamp-to-receipt p50/p95/p99/max were 188/214/215/215 ms, with 0 over 1,000 ms.
- This smoke test is not the mandatory load test: its range is derived from clients rather than an independent final database boundary, the timestamp precedes commit, replay is not separated, duration is short, and no reconnect or two-instance scenario was executed. The running server preceded the latest prediction source changes.

## Changes and remaining work

Prediction submission now takes the same match-row lock as ball generation, validates over range and checks for any first delivery (legal or illegal). Ranking has stable user-ID tie-breaking and includes user ID and accuracy. Settlement, live leaderboard events, transaction integration tests and a working prediction frontend remain missing.

Simulator fencing, rollback integration tests, cross-instance behavior, failover, Redis outage recovery and full load verification remain unexecuted. No AI provider integration, real-provider test, asynchronous AI commentary or AI moderation was implemented. Current chat moderation remains deterministic only. Do not claim phase completion.
