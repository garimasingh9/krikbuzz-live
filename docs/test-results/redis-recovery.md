# Redis recovery verification

- Started existing Docker Desktop and the project's Redis service via `docker compose up -d redis`.
- Redis 7.4.12 reported `PONG`; Compose reported the container healthy and bound to `127.0.0.1:6379`.
- `mvn -B test`: build succeeded; one existing unit test passed and the opt-in Redis test was skipped.
- With `RUN_REDIS_TESTS=true`, `ChatRateLimiterRedisTest` passed against the local container: first five admissions allowed, sixth denied.
- The PostgreSQL-backed application restarted successfully. A newly registered uniquely named local test fan sent five chat messages successfully; the sixth returned HTTP 429. This created a test fan and five chat records in the development database; they were not deleted.
- Pub/Sub, transactional outbox, distributed simulator coordination, replay correctness, two-instance behavior, Redis restart recovery and 50-client load performance were not implemented or tested.
