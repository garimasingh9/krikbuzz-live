# AI guardrails

Provider credentials are loaded into the backend environment. The intended commentary design is asynchronous, but commentary jobs are not yet implemented. Incoming chat uses a deterministic safety filter before any optional provider review. Ask Match rejects unsupported data questions rather than generating facts.

Current implementation status: persistent commentary jobs exist, but their end-to-end reliability and provider quota behavior need more testing. `AI_MODERATION_ENABLED` defaults to false; when explicitly enabled, only exact `SAFE` or `BLOCK` responses are accepted, and provider errors/invalid output return HTTP 503. Disabled mode uses deterministic checks only and is not AI moderation. Provider output can be unreliable and prompt injection remains a risk; real moderation evaluation has not been performed.

Security update: the provider additionally requires `AI_EXTERNAL_REQUESTS_ENABLED=true`, which defaults to false. The existing moderation prompt transmits user-supplied chat text, so it is not authorized by a simulated-cricket-facts-only approval. Commentary jobs now exist, but the live provider must remain off until billing status and the required security approval are verified.
