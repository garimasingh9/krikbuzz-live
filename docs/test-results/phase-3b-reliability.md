# Phase 3B verification

- `RUN_REDIS_TESTS=true .\mvnw.cmd -B test`: 3 tests passed, 0 failures, 0 skipped. The new history unit test covers a legal boundary, an illegal delivery, a wicket, innings and cycle transitions. The data model does not distinguish wide from no-ball.
- `npm run build`: Vite production build passed.
- After restarting the PostgreSQL-backed application, `GET /api/matches/demo/balls?since=0` returned HTTP 200 and 541 events. The first three post-ball run totals were 0, 3, and 4, with legal-ball counts 1, 2, and 3.
- Replay concurrency, deduplication, reconciliation, transaction rollback, outbox recovery, ownership, failover, two-instance operation, Redis outage and load tests were not executed. The existing replay/live race remains.

## Historical limitations

The event history recalculates score from all stored balls grouped by match cycle and innings. This preserves existing records and produces a post-ball snapshot for recorded runs, wickets and legal-ball counts. Player identities, extra types, targets and true innings state are absent from older rows and are not invented. The query currently reads the entire match history on each request and is not suitable for large histories. Previous event delivery and score accuracy cannot be verified for events missing from the stored log.

## Next task

Implement and test a bounded per-session replay state machine, then match-level PostgreSQL reconciliation. Do not start two automatic simulator instances until fencing and ownership tests pass.
