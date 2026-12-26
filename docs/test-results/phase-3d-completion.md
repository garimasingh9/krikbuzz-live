# Phase 3D verification (partial)

- `RUN_REDIS_TESTS=true .\mvnw.cmd -B test`: 8 tests passed, zero failed or skipped. Five `OrderedBallSessionTest` cases include controlled replay/live overlap, duplicate delivery, gap recovery, replay across multiple pages, a separate slow sender, and overflow closure. These are unit tests, not distributed integration tests.
- `npm run build`: Vite production build passed.
- Restarted the PostgreSQL-backed backend. An independent native WebSocket client requested `since=708` and received 261 contiguous events 709–969, including a live event, over multiple replay pages. This is a single-client smoke test, not a load test.

## Changes and limits

Each socket is registered before its worker captures a committed match sequence and retrieves pages of at most 128 balls through that boundary. Redis events are queued and sequence-deduplicated during replay. The session's pending buffer and shared worker executor are bounded; overflow or delivery failure closes the connection. Periodic reconciliation reads the latest sequence once per active match and routes indexed pages through the same session pipeline. REST history is intentionally untruncated and remains unbounded in memory.

The high-water, reconciliation, missed-final-event, rollback, real slow-client and transition behavior have not been integration-tested. The executor has finite capacity and can reject clients during overload. No proof of latency or complete distributed reliability is claimed. Fenced simulator ownership is not implemented; do not start a second automatic simulator. Two-instance, failover, Redis outage, and 50-client tests were not run.
