# Krikbuzz Live contributor guide

## Architecture
`backend` is Spring Boot 3 with REST and native WebSockets. `frontend` is React/Vite. PostgreSQL is authoritative in production and Redis is a cross-instance notification/rate-limit layer. Development uses H2.

## Conventions
Use immutable request/response records, constructor injection, validated request bodies, and UTC timestamps. Preserve the `/api` and `/ws` contracts. Never put secrets in source or frontend bundles.

## Commands
`cd backend; mvn test` runs the backend suite. `cd frontend; npm install; npm run test; npm run build` verifies the client. `docker compose up --build` starts the production-shaped stack.

## Constraints
The simulator is deterministic and must not depend on AI. AI calls are optional and fall back safely. WebSocket ball `seq` values are monotonically increasing per match.
