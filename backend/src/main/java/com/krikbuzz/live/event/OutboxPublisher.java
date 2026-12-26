package com.krikbuzz.live.event;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final String channelPrefix;
    public OutboxPublisher(JdbcTemplate jdbc, StringRedisTemplate redis, @org.springframework.beans.factory.annotation.Value("${krikbuzz.redis-channel-prefix:krikbuzz}") String channelPrefix) { this.jdbc = jdbc; this.redis = redis; this.channelPrefix=channelPrefix; }
    @Scheduled(fixedDelayString = "${krikbuzz.outbox-interval-ms:250}")
    @Transactional
    public void publishPending() {
        var events = jdbc.queryForList("select id, match_id, payload, attempts from outbox_events where published_at is null and next_attempt_at <= CURRENT_TIMESTAMP order by id limit 50 for update skip locked");
        for (var event : events) {
            long id = ((Number) event.get("id")).longValue();
            try {
                redis.convertAndSend(channelPrefix + ":match:" + event.get("match_id") + ":events", (String) event.get("payload"));
                jdbc.update("update outbox_events set published_at=CURRENT_TIMESTAMP, last_error=null where id=?", id);
            } catch (RuntimeException ex) {
                int attempts = ((Number) event.get("attempts")).intValue() + 1;
                long delayMs = Math.min(30000L, 250L * (1L << Math.min(attempts, 7)));
                jdbc.update("update outbox_events set attempts=?, next_attempt_at=?, last_error=? where id=?", attempts, java.sql.Timestamp.from(java.time.Instant.now().plusMillis(delayMs)), "Redis publication failed", id);
                log.warn("Outbox event {} publication failed; retry scheduled", id);
                break;
            }
        }
    }
}
