# Backend recovery verification

- `java -version` hung inside the sandbox but succeeded outside it: Java 25.0.2. A Java 21 installation was not found in the inspected Java directories. Compilation targets release 21.
- `backend\mvnw.cmd -B test` outside the sandbox: BUILD SUCCESS; 1 test, 0 failures, 0 errors, 0 skipped. This test does not start Spring or test concurrency.
- `backend\mvnw.cmd -B spring-boot:run` outside the sandbox: started with H2. Flyway applied migration V1. `GET http://localhost:8080/api/health` returned `{"status":"ok"}`. This startup preceded the latest transactional changes; those changes were compiled afterward but not runtime-tested.
- `docker compose config -q`: passed after fixing malformed YAML.
- Docker client 29.6.1 and Compose 5.2.0 are installed; Docker Desktop Linux engine was unavailable. PostgreSQL and Redis connectivity were not verified.
- No WebSocket, prediction, auth integration, or 50-client tests were executed.
