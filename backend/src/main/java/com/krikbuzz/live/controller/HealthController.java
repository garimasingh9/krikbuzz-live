package com.krikbuzz.live.controller;

import java.util.Map;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.concurrent.atomic.AtomicReference;

@RestController
public class HealthController {
    private static final Logger log=LoggerFactory.getLogger(HealthController.class);
    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final AtomicReference<String> lastState=new AtomicReference<>("");
    public HealthController(JdbcTemplate jdbc,StringRedisTemplate redis){this.jdbc=jdbc;this.redis=redis;}
    /** Liveness avoids restart storms during an external dependency outage. */
    @GetMapping("/api/live") public Map<String,String> live(){return Map.of("status","ok");}
    /** The public health contract is successful only when essential dependencies respond. */
    @GetMapping("/api/health") public ResponseEntity<Map<String,String>> health(){
        boolean database=false,cache=false;
        try { database=Integer.valueOf(1).equals(jdbc.queryForObject("select 1",Integer.class)); } catch (RuntimeException ignored) { }
        try { cache="PONG".equalsIgnoreCase(redis.execute((org.springframework.data.redis.core.RedisCallback<String>) connection->connection.ping())); } catch (RuntimeException ignored) { }
        String state="database="+(database?"up":"down")+" redis="+(cache?"up":"down");
        if(!state.equals(lastState.getAndSet(state)))log.info("Dependency readiness changed: {}",state);
        if(database&&cache)return ResponseEntity.ok(Map.of("status","ok"));
        return ResponseEntity.status(503).body(Map.of("status","unavailable"));
    }
}
