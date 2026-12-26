# Submission and deployment assessment

**Status: not yet ready for public deployment or a complete mandatory-feature claim.** No numerical rubric score is assigned because the available evidence does not establish every criterion.

Cloud preparation update: Neon pooled PostgreSQL connectivity was authenticated over TLS; Render CLI and Vercel dashboard access are available. A free Render blueprint was created for the pushed source, but its first sync is paused pending database, Redis and CORS environment values. Upstash OAuth is authorized and its console CLI returned `PONG`; application-to-Redis connectivity and all public deployment behavior remain unverified. The backend Docker image built, and the latest isolated backend suite passed 32 tests with none skipped; the frontend suite passed 12 tests and its production build passed. No public services were deployed.

| Area | Evidence | Remaining work |
| --- | --- | --- |
| Authentication | Local synthetic signup/login and history isolation passed; mocked frontend tests cover route guards, refresh and logout. | Real-browser journeys, comprehensive authorization and abuse testing remain. |
| Cricket data | Local recorded-delivery summary and attributed second-innings scorecard were observed; player/innings calculations have isolated tests. | Historical player attribution is unavailable by design; full cricket rules and end-to-end scorecard coverage remain incomplete. |
| WebSockets | 50 local clients received 48 independently read committed deliveries over two minutes without observed gaps, duplicates or reordering; a separate client recovered three missed deliveries while 50 remained connected in a later run. | Event timestamps are not commit timestamps. Commit-to-receipt latency, replay-to-live transition under load and production behavior remain unverified. |
| Predictions and chat | Synthetic local submission, duplicate rejection, settlement, leaderboard event, two-client chat and rate limiting were observed. Isolated tests covered duplicate prediction concurrency, serialized settlement and delivery rollback. | Additional races, outage recovery and browser journeys remain. |
| AI | Persistent commentary worker, quota controls and deterministic fallbacks exist; isolated mocked tests cover the provider and a delayed worker. | External AI requests are disabled. Billing and security approval, real-provider smoke tests, AI innings summaries and authorized moderation are outstanding. The delayed-worker test is not a native-WebSocket load test. |
| Frontend | Public landing and protected dashboard are implemented; component tests and production build passed. | Browser/mobile accessibility audit, genuine screenshots and full user journeys remain. |
| Deployment | Compose, CI, environment template and same-origin proxy are configured for review. | TLS ingress, production secrets, backup/restore, monitoring, hardening and an actual public deployment are not verified. Container image tags remain mutable and bit-for-bit reproducibility is not established. |
| Bonus | Voice input has source-level support. | PWA/offline scorecards, push notifications, fencing and two-instance failover are not verified. |

The [functional continuation report](docs/test-results/final-functional-continuation.md) records the earlier local test conditions and retained synthetic records. An earlier isolated database test initially used the application Redis channel and could have published a test event; subsequent tests use separate Redis and a test-specific channel prefix. No existing development database records were reset.

The history scan added during this audit is a best-effort pattern scan of reachable commits and blobs, not proof that all encoded or unknown credentials are absent. Never publish credential values; investigate any candidates privately and rotate any real exposed secret.
