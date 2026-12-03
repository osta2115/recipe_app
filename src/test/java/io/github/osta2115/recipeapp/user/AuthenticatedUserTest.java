package io.github.osta2115.recipeapp.user;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;

import static org.assertj.core.api.Assertions.assertThat;

class AuthenticatedUserTest {

    private final User user = AuthenticatedUserFixtures.user("test", "test@test.xd", "{bcrypt}hash");

    @Test
    void shouldCopyUserData() {
        AuthenticatedUser authenticatedUser = AuthenticatedUser.from(user);

        assertThat(authenticatedUser.getUuid()).isEqualTo(user.getUuid());
        assertThat(authenticatedUser.getNickname()).isEqualTo("test");
        assertThat(authenticatedUser.getEmail()).isEqualTo("test@test.xd");
        assertThat(authenticatedUser.getRole()).isEqualTo(UserRole.USER);
        assertThat(authenticatedUser.getPassword()).isEqualTo("{bcrypt}hash");
    }

    @Test
    void shouldReturnEmailAsUsername() {
        AuthenticatedUser authenticatedUser = AuthenticatedUser.from(user);

        assertThat(authenticatedUser.getUsername()).isEqualTo("test@test.xd");
    }

    @Test
    void shouldMapRoleToAuthorityWithRolePrefix() {
        AuthenticatedUser authenticatedUser = AuthenticatedUser.from(user);

        assertThat(authenticatedUser.getAuthorities())
                .extracting(GrantedAuthority::getAuthority)
                .containsExactly("ROLE_USER");
    }

    @Test
    void shouldClearPasswordWhenCredentialsErased() {
        AuthenticatedUser authenticatedUser = AuthenticatedUser.from(user);

        authenticatedUser.eraseCredentials();

        assertThat(authenticatedUser.getPassword()).isNull();
        assertThat(authenticatedUser.getUsername()).isEqualTo("test@test.xd");
    }
}
