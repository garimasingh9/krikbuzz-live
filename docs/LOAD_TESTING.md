# Load testing

Run `k6 run tests/load/ws-50.js` after the backend is running. It opens 50 clients, asserts increasing sequences for every received ball, and exposes WebSocket connection checks. Use `WS_URL` to target a reverse-proxy endpoint. Capture the k6 terminal output in `docs/test-results/` after a real run; no result file is checked in because it would be fabricated.
