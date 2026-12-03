package io.github.osta2115.recipeapp.user;

import io.github.osta2115.recipeapp.base.PostgresTestcontainer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

/**
 * Ograniczenia bazy na prawdziwym PostgreSQL (schemat z Flyway).
 * <p>
 * Unikalne indeksy na {@code lower(...)} to jedyna ochrona przed wyścigiem przy rejestracji – sprawdzenie
 * {@code existsBy...} w serwisie przepuści dwa równoległe żądania (notes, sekcja „Walidacja”).
 * Asercja na nazwę indeksu pilnuje, że błąd pochodzi z właściwego ograniczenia, a nie np. z {@code NOT NULL}.
 */
@DataJpaTest
class UserRepositoryTest implements PostgresTestcontainer {

    @Autowired
    UserRepository repository;

    @Test
    void shouldRejectUsernameDifferingOnlyInCase() {
        repository.saveAndFlush(AuthenticatedUserFixtures.user("Kasia", "first@test.xd", "{bcrypt}hash"));

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> repository.saveAndFlush(AuthenticatedUserFixtures.user("kasia", "second@test.xd", "{bcrypt}hash")))
                .satisfies(exception -> assertThat(exception.getMostSpecificCause().getMessage()).contains("uq_users_username_lower"));
    }

    @Test
    void shouldRejectEmailDifferingOnlyInCase() {
        repository.saveAndFlush(AuthenticatedUserFixtures.user("first", "Test@Test.xd", "{bcrypt}hash"));

        assertThatExceptionOfType(DataIntegrityViolationException.class)
                .isThrownBy(() -> repository.saveAndFlush(AuthenticatedUserFixtures.user("second", "test@test.XD", "{bcrypt}hash")))
                .satisfies(exception -> assertThat(exception.getMostSpecificCause().getMessage()).contains("uq_users_email_lower"));
    }
}
