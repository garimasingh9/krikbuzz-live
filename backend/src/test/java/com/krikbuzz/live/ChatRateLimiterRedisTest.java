package com.krikbuzz.live;

import com.krikbuzz.live.service.ChatRateLimiter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named = "RUN_REDIS_TESTS", matches = "true")
class ChatRateLimiterRedisTest {
    @Test void permitsFiveAndRejectsSixth() {
        var factory = new LettuceConnectionFactory("localhost", 56379);
        factory.afterPropertiesSet();
        try {
            var template = new StringRedisTemplate(factory);
            var limiter = new ChatRateLimiter(template);
            String id = UUID.randomUUID().toString();
            for (int i = 0; i < 5; i++) assertTrue(limiter.allow(id, "test"));
            assertFalse(limiter.allow(id, "test"));
        } finally { factory.destroy(); }
    }
}
