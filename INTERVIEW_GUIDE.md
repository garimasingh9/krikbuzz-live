# Krikbuzz Live interview guide

This project is a fictional cricket demo. Use the [public audit](docs/test-results/public-submission-audit.md) for measured results and the [evaluation report](FINAL_EVALUATION_REPORT.md) for outstanding work. Avoid claiming that source-level features or local tests prove production guarantees.

1. **What is the architecture?** React/Vite uses REST and native WebSockets from Spring Boot; PostgreSQL stores authoritative state and Redis carries notifications and rate-limit data.
2. **Why Spring Boot?** It supplies transaction management, validation, security and integration with PostgreSQL and Redis in one Java service.
3. **Why PostgreSQL?** Match state, balls, predictions and outbox rows need durable transactions and consistent queries.
4. **Why Redis?** Pub/Sub distributes match events and a sorted-set script enforces chat rate limits. Redis is not the authoritative ball history.
5. **What is the delivery sequence?** Each committed ball has a per-match monotonically increasing sequence, used as a replay cursor.
6. **How does reconnect work?** A client reconnects with its last sequence; the server reads ordered committed history and coordinates replay with live notifications.
7. **What is a replay boundary?** A captured high-water sequence bounds the initial historical read before buffered live events are drained.
8. **How are duplicates avoided?** The session discards sequences at or below its cursor and orders pending ball events by sequence.
9. **What happens after a missed notification?** Match-level reconciliation reads committed history; outage and multi-instance scenarios still need broader verification.
10. **What is the outbox?** The match transaction writes an event row alongside the ball; a publisher sends committed rows to Redis and retries failures.
11. **Does an outbox guarantee exactly-once delivery?** No. Retries can produce duplicates; consumers must tolerate them, and the end-to-end guarantees need continued testing.
12. **How are predictions locked?** Submission locks the match row and checks for recorded deliveries for the chosen over before saving.
13. **How are duplicate predictions prevented?** The service checks under the match lock and the database also has a uniqueness constraint.
14. **How is an over settled?** Recorded runs, including represented extras, determine the bucket; open predictions are updated and a leaderboard event is enqueued.
15. **How are points assigned?** An exact bucket earns 10, an adjacent bucket 3, and the remaining bucket 0.
16. **What concurrency evidence exists?** Isolated PostgreSQL tests exercised duplicate submission, match-locked settlement and a delivery rollback; not every possible race is proven.
17. **What happens to historical player data?** Old deliveries without player attribution remain explicitly unattributed; player statistics are not invented.
18. **How are scorecards calculated?** New attributed delivery records provide batter runs, legal balls, wickets and bowler figures for the current match cycle.
19. **What is the chat limit?** A Redis-backed sliding window allows five messages per user and match in ten seconds.
20. **How is access controlled?** JWT authentication and server-side role rules protect fan actions and admin simulation; client route guards are only a UI boundary.
21. **Where is the session held?** The browser uses session storage; server validation occurs before mounting the dashboard. This choice has XSS implications.
22. **How are questions grounded?** The implemented Ask Match path answers a small set of recognized questions from stored match fields and refuses unsupported ones.
23. **Are hallucinations prevented?** The commentary worker accepts only a tightly constrained factual phrase; no general system can guarantee hallucination prevention. External AI remains disabled pending approval.
24. **Does the match wait for AI?** Commentary work is queued and executed separately from delivery generation; a mocked delayed-worker test exists, not a full public AI load test.
25. **What happens when AI fails?** Deterministic commentary remains available and the worker has bounded attempts and fallback states.
26. **How would horizontal scaling work?** Shared PostgreSQL, Redis notifications and replay can support multiple readers, but simulator ownership fencing and failover must be implemented and tested first.
27. **What breaks first at 100,000 fans?** It is unmeasured; likely constraints include socket connections, per-match fan-out, database replay load and network bandwidth. Load-test and profile before claiming a limit.
28. **What was actually measured?** A public two-minute 50-client run observed 48 checked committed events per client without gaps; event-timestamp p99/max were 1,377/1,585 ms, not commit latency.
29. **What are the free-hosting limits?** Idle Render free services spin down, so the simulator cannot be assumed always active; quotas and cold starts require operational planning.
30. **What are the main tables?** `matches`, `balls`, `predictions`, `users`, `chat_messages`, `outbox_events` and commentary job/usage tables; Flyway migrations define the actual schema.

Latest evidence: local tests cover next-over validation, duplicate submission, transaction rollback, settlement and an initial illegal delivery. A public 50-client retry did not connect because the backend returned 502; do not present it as a successful latency test. AI highlights and live Gemini verification remain outstanding.
