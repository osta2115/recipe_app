package io.github.osta2115.recipeapp.base;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Singleton container: jeden PostgreSQL na całą JVM, współdzielony przez wszystkie konteksty testowe.
 * <p>
 * Test podłącza bazę przez {@code implements PostgresTestcontainer}. Spring Boot znajduje statyczne pole
 * z {@code @ServiceConnection} w hierarchii klasy testowej i rejestruje tylko beany {@code ConnectionDetails}.
 * Sam kontener nie jest beanem, więc zamknięcie kontekstu go nie zatrzymuje. Kontener zatrzymuje Ryuk
 * po zakończeniu JVM.
 */
public interface PostgresTestcontainer {

    @ServiceConnection
    PostgreSQLContainer POSTGRES = startContainer();

    private static PostgreSQLContainer startContainer() {
        PostgreSQLContainer container = new PostgreSQLContainer("postgres:18");
        container.start();
        return container;
    }
}
