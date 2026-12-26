# Mandatory verification: partial

- `RUN_POSTGRES_TESTS=true RUN_REDIS_TESTS=true .\mvnw.cmd -B test`: 13 tests passed, none skipped or failed.
- An isolated PostgreSQL 16.16 container applied Flyway V1–V4. The settlement test inserted a four and one illegal extra, verified total five, scoring 10/3/0, rollback of settlement updates, and a repeated settlement returning zero updates. The temporary test container and its disposable data were removed after the test; development database records were not touched.
- The test does not cover concurrent submissions, concurrent settlement, a whole ball-generation transaction, live leaderboard events, restart persistence, or incomplete innings end.
- Real AI provider integration, live leaderboard/chat broadcasts, AI commentary, frontend completion, and the mandatory two-minute 50-client test were not implemented or executed in this pass. No Gemini or Groq key was configured in the previously checked environment.
