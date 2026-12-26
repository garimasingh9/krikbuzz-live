# Testing

Planned commands: `mvn test`, `npm run test`, `npm run build`, and `k6 run tests/load/ws-50.js`. Results are intentionally not fabricated; run them in an environment with Java 21 and npm access.

Local PostgreSQL recovery: Spring Boot connected to PostgreSQL 16.13, applied V1, passed Hibernate validation, and returned `{"status":"ok"}`. The demo match and 11 stored ball records were observed. `mvn -B test` passed one unit test; this was not a PostgreSQL integration test. `npm run build` passed. Restart persistence, auth and prediction persistence, isolated database integration tests, and load tests remain unverified.
