# Scaling

At the tested design target, connections are partitioned by match. A production deployment runs a single simulator owner per match using a database/distributed lock, publishes committed outbox events through Redis, and each node fans out locally. Slow clients need bounded outbound queues and disconnection; future 100k-fan work requires connection-memory, bandwidth, and Redis/load-balancer testing.
