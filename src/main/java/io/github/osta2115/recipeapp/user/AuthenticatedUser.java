package io.github.osta2115.recipeapp.user;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.io.Serial;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Principal zalogowanego użytkownika – trafia do {@code SecurityContext} i sesji.
 * <p>
 * Osobna klasa zamiast {@code User implements UserDetails}: encja nie staje się częścią API security,
 * a do sesji nie trafia obiekt Hibernate.
 * <p>
 * Klasa, nie record: {@link #eraseCredentials()} musi wyzerować hash hasła po uwierzytelnieniu
 * ({@code ProviderManager} woła ją sam), żeby hash nie siedział w sesji.
 */
@Getter
@AllArgsConstructor(access = AccessLevel.PRIVATE)
public final class AuthenticatedUser implements UserDetails, CredentialsContainer {

    @Serial
    private static final long serialVersionUID = 1L;

    private final UUID uuid;
    private final String nickname;
    private final String email;
    private final UserRole role;
    private String password;

    static AuthenticatedUser from(User user) {
        return new AuthenticatedUser(user.getUuid(), user.getUsername(), user.getEmail(), user.getRole(), user.getPasswordHash());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role.name()));
    }

    @Override
    public String getUsername() {
        return email;
    }

    @Override
    public void eraseCredentials() {
        password = null;
    }
}
