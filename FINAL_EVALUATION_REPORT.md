# Submission-readiness assessment

**Decision: not submission-ready.** A numerical score cannot be defended from the currently available evidence: the rubric's grading rules and full contract-test results are unavailable. No mandatory or bonus points are claimed.

Latest evidence: a 120-second local 50-client WebSocket run delivered an independently read range of 48 committed events to every client without observed gaps, duplicates or reordering. Event-timestamp-to-receipt p50/p95/p99/max was 145/266/271/271 ms; this is not commit-to-receipt latency. A separate single-client replay recovered three missed events. The complete mandatory latency and reconnect-under-load criteria remain unproven. Local API journey and recorded-delivery innings-summary details are in `docs/test-results/final-functional-continuation.md`; player scorecards, browser journeys and AI innings summaries remain incomplete.

Further local testing observed a real synthetic prediction settlement, leaderboard WebSocket event and matching leaderboard. Two concurrent match-locked settlement attempts produced one settlement and one outbox event in isolated PostgreSQL. The backend suite passed 23 tests with no skips; the frontend suite passed 11 tests and its production build passed. These checks do not establish prediction-versus-delivery race safety or full delivery rollback.

Latest continuation: prediction history is implemented with an authenticated, user-scoped query and frontend display. A backend run against isolated PostgreSQL and Redis passed 20 tests with none skipped; frontend tests (2) and the TypeScript/Vite build passed. A synthetic fan successfully signed up, logged in and retrieved an empty history, while anonymous history returned 401. The synthetic fan remains in the development database. This does not prove cross-user isolation end to end or database concurrency.

The user-started AI-disabled backend initially returned healthy, but ports 8080 and 5173 later became unreachable from the current environment, preventing browser and load verification. No external Gemini requests were made in this continuation. The mandatory two-minute 50-client test, scorecards, offline recovery, AI innings summaries, safe asynchronous moderation, mobile/accessibility verification and deployment checks remain incomplete or unverified.

| Criterion | Maximum | Evidence and remaining gaps |
| --- | ---: | --- |
| Authentication and roles | 10 | Source exists; full authorization and privilege-escalation integration coverage missing. |
| Live feed and model | 12 | PostgreSQL ball persistence and snapshots exist; full cricket rules and innings data incomplete. |
| Real-time delivery | 20 | Replay unit tests and limited single-instance smoke tests exist; rollback, outage and required 2-minute load verification missing. |
| Predictions and leaderboard | 15 | Isolated settlement test passed; concurrency and leaderboard event end-to-end checks missing. |
| Chat | 10 | One chat message reached two local clients; AI moderation and duplicate handling missing. |
| AI | 18 | Gemini response and a commentary update observed; moderation, summaries, quotas under load and full integration remain unverified. |
| Engineering quality | 15 | Backend and two frontend unit tests passed; frontend end-to-end, concurrency, security and deployment coverage is incomplete. |
| Bonus | 30 | No bonus feature verified end-to-end. |

The previous 15-second, 50-client smoke test is not the mandatory performance test and does not establish the one-second target. No public deployment has been performed or verified. See `docs/test-results/final-implementation-sprint.md` for the latest evidence.

Latest security review: the provider now has a default-off external-request gate. The existing moderation flow can send arbitrary user chat text and must remain disabled under the user's simulated-cricket-facts-only authorization. Billing status and a live approved launch are not independently verified. The latest backend test run discovered 19 tests, with 16 passed and 3 infrastructure-dependent tests skipped; frontend tests and build previously passed. The frontend dev server started, while the backend was not reachable.
