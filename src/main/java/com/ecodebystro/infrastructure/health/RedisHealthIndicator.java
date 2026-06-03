package com.ecodebystro.infrastructure.health;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.stereotype.Component;

/**
 * Health indicator que valida conectividad real contra Redis.
 */
@Component("redis")
@RequiredArgsConstructor
public class RedisHealthIndicator implements HealthIndicator {

    private final RedisConnectionFactory redisConnectionFactory;

    /**
     * Ejecuta PING contra Redis para comprobar disponibilidad.
     *
     * @return estado de salud de Redis
     */
    @Override
    public Health health() {
        try (RedisConnection connection = redisConnectionFactory.getConnection()) {
            String response = connection.ping();
            if ("PONG".equalsIgnoreCase(response)) {
                return Health.up().withDetail("response", response).build();
            }
            return Health.down().withDetail("response", response).build();
        } catch (Exception exception) {
            return Health.down(exception).build();
        }
    }
}
