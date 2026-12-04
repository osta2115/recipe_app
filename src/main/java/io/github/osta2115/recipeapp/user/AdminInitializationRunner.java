package io.github.osta2115.recipeapp.user;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.Set;

import static java.util.stream.Collectors.joining;

/**
 * Tworzy pierwszego admina przy starcie aplikacji ze zmiennych {@code APP_ADMIN_EMAIL}, {@code APP_ADMIN_PASSWORD}, {@code APP_ADMIN_USERNAME}.
 * <ul>
 *     <li>brak wszystkich zmiennych – ostrzeżenie, admin nie powstaje, start bez błędu,</li>
 *     <li>zmienne częściowe lub niepoprawne – błąd startu (pomyłka w konfiguracji, nie świadomy brak),</li>
 *     <li>poprawne – serwis tworzy admina, jeśli żadnego jeszcze nie ma.</li>
 * </ul>
 * Walidacja tymi samymi regułami co rejestracja ({@code @ValidPassword}, format e-maila, długość nicku) – Bean Validation nie uruchamia się sama poza kontrolerem
 * z {@code @Valid}, więc wywołujemy ją jawnie.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@EnableConfigurationProperties(AdminProperties.class)
class AdminInitializationRunner implements ApplicationRunner {

    private final Validator validator;
    private final UserService userService;
    private final AdminProperties adminProperties;

    @Override
    public void run(ApplicationArguments args) {
        if (adminProperties.isNotConfigured()) {
            log.warn("Initial admin not configured (APP_ADMIN_EMAIL, APP_ADMIN_PASSWORD, APP_ADMIN_USERNAME) - skipping");
            return;
        }

        UserRegistrationRequest adminRequest = adminProperties.toRegistrationRequest();
        validate(adminRequest);
        userService.registerInitialAdmin(adminRequest);
    }

    private void validate(UserRegistrationRequest adminRequest) {
        Set<ConstraintViolation<UserRegistrationRequest>> violations = validator.validate(adminRequest);
        if (violations.isEmpty()) {
            return;
        }

        String details = violations.stream()
                                   .map(violation -> violation.getPropertyPath() + ": " + violation.getMessage())
                                   .sorted()
                                   .collect(joining(", "));
        throw new IllegalStateException("Invalid initial admin configuration (APP_ADMIN_*): " + details);
    }
}
