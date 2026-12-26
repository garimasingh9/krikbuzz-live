# Database design

Flyway V1 creates users, matches, balls, predictions and persisted chat. Ball `(match_id, seq)`, user email, and prediction scope are unique. The ball index supports replay and chat is indexed by match/time.

On the local PostgreSQL 16 database, V1 has been applied successfully and Hibernate validation passed. The match row is pessimistically locked during delivery generation; match and ball writes share a transaction. Publishing is post-commit but is not yet protected by a durable outbox. V1 does not yet contain the complete requested foreign keys, player/innings, summary, leaderboard or outbox tables; additional versioned migrations and tests are required. Never modify the applied V1 migration or run Flyway clean against the development database.
