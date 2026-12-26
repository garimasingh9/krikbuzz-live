# Realtime design

Each ball event contains `type: ball` and monotonically increasing `seq`. Client reconnect is cursor based. Production hardening adds a replay boundary and per-session buffering around subscription so an event cannot fall between replay and live mode.
