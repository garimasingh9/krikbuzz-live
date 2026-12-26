# Architecture

The match engine creates an immutable delivery record, updates match state, then broadcasts a compact native WebSocket event. Reconnects use `since` and replay the PostgreSQL ball log in ascending sequence order. AI-facing features only receive stored, structured facts and use deterministic fallback text.
