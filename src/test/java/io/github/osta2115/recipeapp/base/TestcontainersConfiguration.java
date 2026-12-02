package io.github.osta2115.recipeapp.base;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Singleton container: jeden PostgreSQL na całą JVM, współdzielony przez wszystkie konteksty testowe.
 * Kontener zatrzymuje Ryuk po zakończeniu JVM.
 */
@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18");

    static {
        POSTGRES.start();
    }

    // destroyMethod = "" – zamknięcie jednego kontekstu nie może zatrzymać kontenera współdzielonego z innymi.
    @Bean(destroyMethod = "")
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return POSTGRES;
    }
}
