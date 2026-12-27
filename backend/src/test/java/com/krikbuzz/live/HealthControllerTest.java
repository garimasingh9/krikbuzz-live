package com.krikbuzz.live;

import com.krikbuzz.live.controller.HealthController;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import static org.junit.jupiter.api.Assertions.*;

class HealthControllerTest {
    @Test void readinessFailsClosedForDatabaseOrRedisOutage(){
        class Database extends JdbcTemplate {boolean offline;@Override public <T>T queryForObject(String sql,Class<T> type){if(offline)throw new IllegalStateException("offline");return type.cast(1);}}
        class Cache extends StringRedisTemplate {boolean offline;@Override @SuppressWarnings("unchecked") public <T>T execute(RedisCallback<T> callback){if(offline)throw new IllegalStateException("offline");return (T)"PONG";}}
        var jdbc=new Database();var redis=new Cache();
        var health=new HealthController(jdbc,redis);
        assertEquals(200,health.health().getStatusCode().value());
        assertEquals("ok",health.live().get("status"));
        redis.offline=true;
        assertEquals(503,health.health().getStatusCode().value());
        jdbc.offline=true;
        assertEquals(503,health.health().getStatusCode().value());
    }
}
