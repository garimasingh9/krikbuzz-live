package com.krikbuzz.live.service;

import java.util.List;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;

@Service
public class ChatRateLimiter {
    private static final DefaultRedisScript<Long> LIMIT = new DefaultRedisScript<>("""
        local now = redis.call('TIME')
        local ms = now[1] * 1000 + math.floor(now[2] / 1000)
        redis.call('ZREMRANGEBYSCORE', KEYS[1], '-inf', ms - 10000)
        if redis.call('ZCARD', KEYS[1]) >= 5 then return 0 end
        redis.call('ZADD', KEYS[1], ms, ARGV[1])
        redis.call('PEXPIRE', KEYS[1], 10000)
        return 1
        """, Long.class);
    private final StringRedisTemplate redis;

    public ChatRateLimiter(StringRedisTemplate redis) { this.redis = redis; }

    public boolean allow(String userId, String matchId) {
        String key = "krikbuzz:ratelimit:chat:" + matchId + ":" + userId;
        return Long.valueOf(1).equals(redis.execute(LIMIT, List.of(key), UUID.randomUUID().toString()));
    }
}
