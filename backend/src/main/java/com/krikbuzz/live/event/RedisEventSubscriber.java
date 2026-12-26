package com.krikbuzz.live.event;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.websocket.MatchSocketHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import java.util.Map;

@Configuration
public class RedisEventSubscriber {
    private static final Logger log = LoggerFactory.getLogger(RedisEventSubscriber.class);
    @Bean RedisMessageListenerContainer matchEvents(RedisConnectionFactory factory, ObjectMapper mapper, MatchSocketHandler handler, @org.springframework.beans.factory.annotation.Value("${krikbuzz.redis-channel-prefix:krikbuzz}") String prefix) {
        var container = new RedisMessageListenerContainer();
        container.setConnectionFactory(factory);
        container.addMessageListener((message, pattern) -> {
            try {
                Map<String,Object> event = mapper.readValue(message.getBody(), new TypeReference<>() {});
                Object type=event.get("type");
                if (event.get("matchId") instanceof String &&
                    (("ball".equals(type) && event.get("seq") instanceof Number) || "chat".equals(type) || "leaderboard".equals(type) || "commentary".equals(type))) handler.broadcastRedis(event);
            } catch (Exception ex) { log.warn("Invalid Redis match event ignored"); }
        }, new PatternTopic(prefix + ":match:*:events"));
        return container;
    }
}
