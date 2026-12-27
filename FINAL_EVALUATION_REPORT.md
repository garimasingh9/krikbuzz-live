# Submission and deployment assessment

**Recommendation: do not submit as a fully complete assignment yet.** The application is publicly reachable, but mandatory requirements remain unverified or incomplete. No numerical rubric score is assigned because the assignment does not specify how to award partial points within each category.

Public audit update: the provided Vercel frontend and Render backend responded over HTTPS, and one WSS delivery and the public CORS policy were observed. Synthetic public signup/login and server-side fan authorization checks passed. A browser journey verified signup, login, logout, changing live scores, bowling scorecard, Ask Match and prediction submission. A public 50-client test received all 48 independently checked committed deliveries; event-timestamp p99 was 1,377 ms and maximum 1,585 ms, so the one-second requirement is not established. A separate reconnecting client recovered four missed events and reached live delivery. Details and limits are in [public test evidence](docs/test-results/public-submission-audit.md). The isolated backend suite passed 32 tests with none skipped; frontend tests passed 12 and the production build passed.

| Area | Evidence | Remaining work |
| --- | --- | --- |
| Authentication | Synthetic public browser signup/login/logout and fan-role denial passed; mocked tests cover refresh. | Admin, expiry and comprehensive authorization and abuse testing remain. |
| Cricket data | Public live updates and a current scorecard-to-delivery comparison passed; player/innings calculations have isolated tests. | Historical player attribution is unavailable by design; full cricket rules and complete scorecard coverage remain incomplete. |
| WebSockets | 50 public clients received 48 independently checked committed deliveries without observed gaps, duplicates or reordering; a separate client replayed four events and reached the next live event under load. | Event timestamps are not commit timestamps; p99/max exceeded one second. Commit-to-receipt latency and sustained production scalability remain unverified. |
| Predictions and chat | Synthetic local submission, duplicate rejection, settlement, leaderboard event, two-client chat and rate limiting were observed. Isolated tests covered duplicate prediction concurrency, serialized settlement and delivery rollback. | Additional races, outage recovery and browser journeys remain. |
| AI | Persistent commentary worker, quota controls and deterministic fallbacks exist; isolated mocked tests cover the provider and a delayed worker. | External AI is required to remain disabled; the deployed setting was not independently inspected. Billing and security approval, real-provider smoke tests, AI innings summaries and authorized moderation are outstanding. |
| Frontend | Public landing, route protection and a synthetic browser signup/login/prediction journey were observed; component tests and production build passed. | Mobile accessibility audit, genuine screenshots and remaining user journeys remain. |
| Deployment | Public frontend/backend and one WSS delivery were reachable over HTTPS/WSS. | Production secrets, backup/restore, monitoring, cold start and hardening remain unverified. Container image tags remain mutable and bit-for-bit reproducibility is not established. |
| Bonus | Voice input has source-level support. | PWA/offline scorecards, push notifications, fencing and two-instance failover are not verified. |

The [functional continuation report](docs/test-results/final-functional-continuation.md) records the earlier local test conditions and retained synthetic records. An earlier isolated database test initially used the application Redis channel and could have published a test event; subsequent tests use separate Redis and a test-specific channel prefix. No existing development database records were reset.

Rubric status (maximum points are shown for context, not awarded):

| Mandatory category | Maximum | Status | Key evidence or gap |
| --- | ---: | --- | --- |
| Auth and roles | 10 | PARTIALLY VERIFIED | Public synthetic signup/login and fan simulation denial passed; admin, expiry and full browser tests remain. |
| Live feed and data model | 12 | PARTIALLY VERIFIED | Public sequence and one scorecard-to-delivery comparison passed; full cricket rules and all historical calculations remain. |
| Realtime | 20 | PARTIALLY VERIFIED | Public 50-client ordering and reconnect passed; commit latency and the one-second requirement are unproven. |
| Predictions and leaderboard | 15 | PARTIALLY VERIFIED | Local settlement, event and isolated concurrency passed; full public contract and race coverage remain. |
| Fan chat | 10 | PARTIALLY VERIFIED | Local two-client delivery and rate-limit checks passed; public moderation and full security tests remain. |
| AI features | 18 | BLOCKED | External requests require billing verification and security approval; required provider-backed features remain unverified. |
| Engineering | 15 | PARTIALLY VERIFIED | 32 isolated backend tests, 12 frontend tests and build passed; public browser/mobile and deployment recovery checks remain. |
| Bonus | 30 | NOT VERIFIED | No supported bonus point award. |

Supported numeric totals out of 100 and 30 cannot be calculated objectively from these observations without the rubric's point allocation within each category.

The history scan added during this audit is a best-effort pattern scan of reachable commits and blobs, not proof that all encoded or unknown credentials are absent. Never publish credential values; investigate any candidates privately and rotate any real exposed secret.

## 27 December submission continuation
- Public frontend returned HTTP 200; backend `/api/health` returned HTTP 200 and `{"status":"ok"}`. These checks did not exercise AI or chat.
- Local frontend: 15 tests passed and production build succeeded. Local backend: 34 tests run, 0 failures, 10 skipped (24 passed); PostgreSQL/Redis integration cases were not run because the Docker daemon was unavailable. An initial targeted run failed due to the installed Java 25/Mockito instrumentation combination; the scorecard test was changed to use an ordinary test double and the subsequent full run passed.
- Ask Match now answers current-innings top-scorer questions only when all recorded deliveries have player attribution; it reports ties and refuses when coverage is incomplete. This change is local and is not verified in production.
- Gemini production flags, provider authentication, quota and current billing status were not independently verified. No external AI or public chat request was made. The commentary worker asks the provider to repeat an allowed deterministic phrase and defaults to two provider attempts per minute and 30 per day; this does not establish genuinely generated commentary for every ball. AI-generated innings highlights remain unverified.
- Prior public 50-client test reported event-time p99 1,377 ms and maximum 1,585 ms; it did not measure database commit-to-receipt latency. The one-second acceptance criterion remains unverified. No public performance retest was performed in this continuation.

## AI continuation
Local work adds shared Redis request accounting, batch commentary and conservative grounded-answer validation. These changes are not deployed or live-verified. Focused offline tests passed 5/5 before the final validation adjustment; Redis and PostgreSQL integration tests were unavailable. Redis quota can lose counts on data loss or eviction, and cannot account for other clients of the same Gemini project. AI-generated innings highlights, a controlled five-request harness, live provider verification and moderation privacy review remain outstanding. Keep production AI flags disabled.
- Focused tests rerun after grounding validation: 5 passed, 0 failed; no live Gemini requests.

## 27 December prediction continuation
The local next-over restriction, progress display and history response ordering were tested locally. Disposable PostgreSQL/Redis backend regression: 35 passed, no skips; the separate Redis quota test passed. Frontend: 15 passed and production build passed. The public backend returned 502 or timed out; the new 50-client probe did not connect. AI highlights, provider tests, privacy controls and actual commit-to-receipt latency remain unverified. Do not claim full submission completion.
- Additional PostgreSQL first-delivery transaction-race test passed. Prediction/frontend commit 101605f was pushed; deployment and CI were still in progress at the last check. AI changes remain local and uncommitted.
- Commit 101605f passed CI and was reported live by Render; backend health returned HTTP 200 and frontend served the new prediction text. Two-minute public probe: 50 clients, 49 independently checked committed deliveries, 0 missing/duplicate/out-of-order, four missed events replayed before live. Event-time p50 -320 ms, p95 486 ms, p99 4,749 ms, max 6,045 ms; negative p50 shows clock skew, and commit-to-receipt latency remains unmeasured. A public synthetic account/prediction test was rejected by automatic approval review because it would persist production records.

## Latest synthetic verification
A synthetic production account and one prediction were retained after explicit approval. Signup/login and prediction history passed; duplicate submission returned 409. A later leaderboard read showed one matching synthetic fan with 3 points, but target-over facts and authenticated history were not retained, so settlement correctness, live leaderboard delivery and reward animation remain unverified. Logout and authenticated mobile layout were not checked. Public landing page at a 390px viewport had no observed horizontal overflow and no console errors.

Local, undeployed work adds queued completed-innings highlights and a recorded-facts fallback. Focused isolated tests: 8 passed, 0 skipped; frontend tests: 15 passed and build passed. Provider output is restricted to generic reactions appended to recorded facts. Gemini remains unverified; Render SSH failed host-key verification and no Gemini requests were made. Do not enable AI flags until the controlled test and privacy/quota review are complete.
