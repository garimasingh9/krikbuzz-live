# Gemini integration evidence

## Recovery verification

- Model discovery using the locally encrypted key listed `gemini-2.5-flash-lite` and `gemini-flash-lite-latest` with `generateContent` support. The first returned HTTP 404 `NOT_FOUND`; the second returned HTTP 200 and a nonempty generated text response. The provider did not disclose a more specific reason for the first result. Free-tier status and sustainable quota were not verified.
- The verified alias is stored in the Git-ignored local `.env.gemini-model` and loaded by `run-local.ps1`. The existing backend was not restarted and no application feature invokes the provider yet.
- Initial test run had one Java 25/Mockito instrumentation error; after fixing the test fixture, `RUN_POSTGRES_TESTS=true RUN_REDIS_TESTS=true .\mvnw.cmd -B test` passed 16 tests, zero failures or skips. The isolated PostgreSQL container was stopped and removed afterward.
- Deterministic Ask Match now refuses unsupported questions such as top scorer and instruction-injection strings instead of matching the substring `score`; it covers only score, run rate, wickets and a simple summary. No Gemini-backed Q&A or moderation is active.
- Persistent commentary jobs, quotas, retries, moderation, summaries, UI integration and two-minute 50-client testing remain unimplemented or unverified.

## Later moderation groundwork

- A disabled-by-default opt-in moderation service was added with mock tests for SAFE, BLOCK, provider failure and malformed output. No live moderation test was run, and account quota/billing tier remains unverified.
- Latest `RUN_REDIS_TESTS=true .\mvnw.cmd -B test`: 16 tests passed, one isolated PostgreSQL test skipped. The running backend predates the moderation change.

- Authenticated `GET /v1beta/models` succeeded using the supplied credential. The response listed `models/gemini-2.5-flash-lite` with generate-content support.
- One minimal `gemini-2.5-flash-lite:generateContent` request returned HTTP 404. No response generation, model availability for this operation, or free-tier quota was verified. No provider billing settings were changed.
- Gemini REST provider source has timeout, two concurrent slots, status handling and empty fallback. It is not wired to product features and does not implement quotas, persistent jobs or retries.
- Maven with Redis enabled: 15 tests discovered, 14 passed, 1 isolated PostgreSQL test skipped. The provider unit test checks disabled/invalid configuration without network requests.
- Credential is encrypted with Windows user-scoped protection in a Git-ignored local file and loaded by `run-local.ps1`; it is not in tracked source.
