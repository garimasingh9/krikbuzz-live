# Public submission audit

Public checks used the Vercel frontend and Render backend provided by the project owner. The frontend, login and dashboard paths returned HTTP 200; the browser displayed the public landing page and redirected an unauthenticated `/dashboard` visit to login. This does not establish browser behavior at mobile widths or the full authenticated UI journey.

Backend health returned HTTP 200 with status `ok`. Public match, leaderboard and chat reads returned 200; anonymous prediction history returned 401. The configured Vercel origin was allowed by CORS, the authenticated POST preflight returned 200, and an unrelated origin returned 403 without an allow-origin header. One WSS client received the next sequence in order. The frontend JavaScript contained the deployed backend origin and did not contain `localhost:8080`. Warm health response was approximately 0.36 seconds; no cold-start test was performed.

Native WebSocket handshake checks also accepted the deployed Vercel origin and rejected an unrelated origin. GitHub's public Actions API reported the latest CI run successful at commit `c50e4d4`, which matched the public `main` branch when checked.

The current backend and frontend Docker images built successfully. The backend regression suite passed 32 tests with no skips against disposable PostgreSQL and Redis; the frontend suite passed 12 tests and the TypeScript/Vite build passed. Disposable test containers were stopped. The production containers were not started or redeployed as part of this audit.

For one stable public snapshot, a scorecard's recorded delivery count, unattributed count, individual batter runs/balls and bowler runs/wickets matched the corresponding current-cycle delivery history (37 attributed deliveries). Boundaries, rates, innings transitions and all historical cycles were not independently checked by this comparison.

One synthetic fan was created in the deployed database and retained. Signup returned 201, login 200, duplicate signup 409, invalid login 401, authenticated prediction history 200, and a fan's simulation request 401. This does not independently verify admin access, expiry, chat moderation or production database/Redis credentials.

In the in-app browser, a second synthetic fan signed up, saw a live dashboard, logged out to the landing page, logged in again, switched to the bowling scorecard, asked the score and submitted a prediction that appeared in history. Score and commentary changed while the dashboard was open. This second fan and prediction were retained. Browser refresh, expiry, chat and mobile widths were not checked in this journey.

## Public WebSocket probe

- 50 continuous clients, 120 seconds, sequence range 446–493 independently read from committed history: 48 deliveries per client, 0 missing, 0 duplicates, 0 out-of-order, 0 early closes and 0 connection errors.
- One additional client disconnected while the 50 remained connected and recovered committed sequences 458–461; the first subsequent live sequence was 462.
- 2,450 total ball messages were observed, including deliveries outside the checked committed range. Event-timestamp-to-receipt latency: p50 133 ms, p95 392 ms, p99 1,377 ms, maximum 1,585 ms.
- The event timestamp precedes database commit and client/server clocks may differ. These are not commit-to-receipt measurements; the mandatory one-second requirement is not established. This test does not prove production scalability or slow-client behavior.
