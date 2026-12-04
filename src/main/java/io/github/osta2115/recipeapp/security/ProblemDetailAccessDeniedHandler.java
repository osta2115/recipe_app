package io.github.osta2115.recipeapp.security;

import io.github.osta2115.recipeapp.common.DomainException;
import io.github.osta2115.recipeapp.common.ErrorCode;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

import static io.github.osta2115.recipeapp.common.ErrorCode.ACCESS_DENIED;
import static io.github.osta2115.recipeapp.common.ErrorCode.INVALID_CSRF_TOKEN;

/**
 * 403 w formacie {@code ProblemDetail} – mechanizm jak w {@link ProblemDetailAuthenticationEntryPoint}.
 * <p>
 * Trafiają tu dwa rodzaje błędów: brak uprawnień zalogowanego użytkownika oraz brak / zły token CSRF
 * ({@code CsrfFilter} woła ten handler bezpośrednio, także dla niezalogowanych; chroni też wylogowanie, bo stoi
 * w łańcuchu przed {@code LogoutFilter}).
 * Osobny kod dla CSRF pozwala frontendowi pobrać nowy token i ponowić żądanie.
 */
@RequiredArgsConstructor
class ProblemDetailAccessDeniedHandler implements AccessDeniedHandler {

    private final HandlerExceptionResolver handlerExceptionResolver;

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) {
        ErrorCode errorCode = accessDeniedException instanceof CsrfException ? INVALID_CSRF_TOKEN : ACCESS_DENIED;
        ModelAndView resolved = handlerExceptionResolver.resolveException(request, response, null, new DomainException(errorCode));
        if (resolved == null && !response.isCommitted()) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
        }
    }
}
