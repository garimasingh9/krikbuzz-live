# Evaluation walkthrough

**Reconnect:** the client persists the highest ball sequence, supplies it as `since`, and receives the authoritative ordered delivery log before continuing with live events. Client-side dedupe ignores any sequence at or below its cursor.

**Grounded AI:** supported question intents call deterministic statistics first. The text response is made only from that fact object; unsupported questions use the explicit unavailable-data response.

**100,000 fans:** WebSocket memory, network fan-out, serialization and slow consumers break first. Scale by match partitioning, shared serialized payloads, queue backpressure, replay caching, read replicas, and dedicated AI workers; no capacity claim has been made for that load.
