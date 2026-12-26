# Distributed realtime verification

- `mvn -B test`: build success; 1 test passed and 1 opt-in Redis test skipped. No outbox, transaction or WebSocket integration test ran.
- Restarted the local PostgreSQL-backed application; Flyway V2 applied successfully and the backend started.
- Read-only PostgreSQL query observed 9 outbox events, all marked published, with highest sequence 420 at query time.
- A separate native WebSocket client subscribed with `since=420` and received a ball event with `seq=421`. This verifies one local delivery only; it does not prove fan-out, replay ordering, outbox rollback, or recovery.
- No two-instance test, outbox retry test, Redis outage test, simulator failover test or 50-client load test was run.

## Known limitations

Replay currently registers the socket and then reads all history without coordinated buffering or deduplication. Redis and replay can race, writes are synchronous and slow clients can block the listener. Historical events use the current score rather than the score at the recorded ball. There is no Redis event reconciliation, durable publication acknowledgement from subscribers, or simulator ownership/fencing. Multiple publisher workers can deliver events out of order, and a publish followed by transaction failure can lead to duplicates. Non-ball events are not wired. These are critical outstanding correctness issues; do not run two simulator instances or claim reliable replay.
