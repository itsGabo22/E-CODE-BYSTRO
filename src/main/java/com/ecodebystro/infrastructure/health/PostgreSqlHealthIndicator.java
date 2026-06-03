package com.ecodebystro.infrastructure.health;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Health indicator que valida conectividad real contra PostgreSQL.
 */
@Component("postgresql")
@RequiredArgsConstructor
public class PostgreSqlHealthIndicator implements HealthIndicator {

    private final DataSource dataSource;

    /**
     * Verifica que el pool pueda entregar una conexion valida a PostgreSQL.
     *
     * @return estado de salud de PostgreSQL
     */
    @Override
    public Health health() {
        try (Connection connection = dataSource.getConnection()) {
            if (!connection.isValid(2)) {
                return Health.down().withDetail("database", "PostgreSQL").withDetail("valid", false).build();
            }
            DatabaseMetaData metaData = connection.getMetaData();
            return Health.up()
                    .withDetail("database", metaData.getDatabaseProductName())
                    .withDetail("version", metaData.getDatabaseProductVersion())
                    .build();
        } catch (Exception exception) {
            return Health.down(exception).withDetail("database", "PostgreSQL").build();
        }
    }
}
