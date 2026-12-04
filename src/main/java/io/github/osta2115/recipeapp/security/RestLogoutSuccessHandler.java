package io.github.osta2115.recipeapp.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.security.web.csrf.CsrfTokenRepository;

/**
 * Odpowiedź wylogowania dla API: 204 zamiast przekierowania i od razu nowy token CSRF (plan v0.28).
 * <p>
 * {@code CsrfLogoutHandler} tylko usuwa stary token – w odróżnieniu od {@code CsrfAuthenticationStrategy} przy logowaniu
 * nie podstawia nowego, więc trzeba go wygenerować i zapisać jawnie. Success handler działa po wszystkich
 * {@code LogoutHandler}-ach, więc nowe cookie trafia do odpowiedzi po usunięciu starego.
 * {@code authentication} jest {@code null}, gdy wylogowuje się ktoś bez sesji – wtedy też 204 (operacja idempotentna).
 */
@RequiredArgsConstructor
class RestLogoutSuccessHandler implements LogoutSuccessHandler {

    private final CsrfTokenRepository csrfTokenRepository;

    @Override
    public void onLogoutSuccess(HttpServletRequest request, HttpServletResponse response, @Nullable Authentication authentication) {
        CsrfToken newToken = csrfTokenRepository.generateToken(request);
        csrfTokenRepository.saveToken(newToken, request, response);
        response.setStatus(HttpServletResponse.SC_NO_CONTENT);
    }
}
