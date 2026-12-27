# Requirements checklist

Statuses reflect the evidence in the [public audit](docs/test-results/public-submission-audit.md) and [evaluation report](FINAL_EVALUATION_REPORT.md); partially verified does not mean every acceptance criterion has passed.

| Requirement | Status | Evidence or remaining gap |
| --- | --- | --- |
| Auth and roles | PARTIALLY VERIFIED | Public signup/login/logout and fan admin denial passed; admin and expiry need verification. |
| Live feed and cricket data | PARTIALLY VERIFIED | Live browser updates and a current scorecard comparison passed; all cricket rules and historical data remain unverified. |
| Ordered WebSocket and replay | PARTIALLY VERIFIED | Public 50-client committed-range and concurrent reconnect passed; commit latency and one-second target remain unproven. |
| Predictions and leaderboard | PARTIALLY VERIFIED | Browser prediction and local settlement/event observed; full deployed race and settlement coverage remains. |
| Chat | PARTIALLY VERIFIED | Two-client delivery and rate limiting previously tested locally; deployed moderation and browser chat remain unverified. |
| AI commentary, Ask and moderation | BLOCKED | Deterministic Ask works; external AI needs security approval and billing verification. |
| Responsive accessibility | PARTIALLY VERIFIED | Landing and desktop browser journey observed; required mobile widths and accessibility audit remain. |
| Isolated engineering tests | PARTIALLY VERIFIED | 32 backend and 12 frontend tests passed; not all API contracts and production failure paths are covered. |
| AI innings highlights | NOT IMPLEMENTED | A deterministic recorded-delivery summary exists; verified AI-generated three-highlight summaries do not. |
| PWA, offline and multi-instance | NOT VERIFIED | Installation, offline scorecards, fencing and failover are not established. |
