package com.krikbuzz.live;

import com.krikbuzz.live.controller.HealthController;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import static org.junit.jupiter.api.Assertions.*;

@EnabledIfEnvironmentVariable(named="RUN_POSTGRES_TESTS",matches="true")
@EnabledIfEnvironmentVariable(named="RUN_REDIS_TESTS",matches="true")
class HealthDependenciesIntegrationTest {
    @Test void readinessReportsRealDependencyFailures(){
        var config=LettuceClientConfiguration.builder().commandTimeout(Duration.ofSeconds(2)).build();
        var liveRedis=new LettuceConnectionFactory(new RedisStandaloneConfiguration("localhost",56379),config);
        var deadRedis=new LettuceConnectionFactory(new RedisStandaloneConfiguration("localhost",56380),config);
        liveRedis.afterPropertiesSet();deadRedis.afterPropertiesSet();
        var liveDb=new DriverManagerDataSource("jdbc:postgresql://localhost:55432/krikbuzz_test?connectTimeout=2","postgres","local-test-only");
        var deadDb=new DriverManagerDataSource("jdbc:postgresql://localhost:55433/krikbuzz_test?connectTimeout=2","postgres","local-test-only");
        try {
            assertEquals(200,new HealthController(new JdbcTemplate(liveDb),new StringRedisTemplate(liveRedis)).health().getStatusCode().value());
            assertEquals(503,new HealthController(new JdbcTemplate(deadDb),new StringRedisTemplate(liveRedis)).health().getStatusCode().value());
            assertEquals(503,new HealthController(new JdbcTemplate(liveDb),new StringRedisTemplate(deadRedis)).health().getStatusCode().value());
        } finally {liveRedis.destroy();deadRedis.destroy();}
    }
}
