package io.github.osta2115.recipeapp.user;

import java.time.Instant;

/**
 * Buduje principal dla testów spoza pakietu {@code user} (np. {@code security}) – konstruktor {@link AuthenticatedUser}
 * jest prywatny, a {@code from(User)} i konstruktor {@link User} package-private. Kod produkcyjny zostaje bez zmian.
 */
public final class AuthenticatedUserFixtures {

    private static final Instant CREATED_AT = Instant.parse("2026-12-03T10:15:30.123456Z");

    private AuthenticatedUserFixtures() {
    }

    public static AuthenticatedUser authenticatedUser(String username, String email, String passwordHash) {
        return AuthenticatedUser.from(user(username, email, passwordHash));
    }

    static User user(String username, String email, String passwordHash) {
        return User.createUser(CREATED_AT, username, email, passwordHash);
    }
}
