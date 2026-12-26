# Phase 3C evidence and remaining work

- `RUN_REDIS_TESTS=true .\mvnw.cmd -B test`: 5 tests passed, 0 failed, 0 skipped. This includes two in-process `OrderedBallSessionTest` cases with latches, plus one Redis limiter test. No PostgreSQL transaction, socket integration, failover or load tests were executed by this command.
- PostgreSQL Flyway V3 applied successfully. A read-only count showed 708 balls and zero null score snapshots at the time of the query. The restarted API returned HTTP 200 for recent history with per-ball scores.
- A local WebSocket smoke client subscribed at sequence 717 and received 718, 719, 720, 721 in ascending order. This is one client and does not establish race-free behavior in production.
- Frontend build was not rerun during this phase; phase 3B's build passed.

## Implemented, not fully verified

An `OrderedBallSession` registers before replay, serializes sends per session, buffers/deduplicates by sequence, and attempts database gap recovery. Its queue and worker executor are bounded; overload closes sessions so clients may reconnect. A timer requests periodic reconciliation. V3 backfills recorded post-ball score totals; new deliveries persist snapshots in their transaction, and history queries use the match/sequence index.

## Critical remaining work

There is no captured replay high-water boundary, no bounded database pagination, and reconciliation currently performs queries per session rather than per match. Large history queries can allocate unbounded memory; no slow-client isolation test has run. Validate transition races, missed-final-event recovery, bounded buffers and rollback with controlled integration tests before claiming reliability. Redis lease plus PostgreSQL fencing is absent; do not run two automatic simulators. Two-instance, failover, Redis outage and 50-client latency tests were not run. Publication ordering, durable consumer reconciliation and frontend contiguous cursor handling remain unresolved.
