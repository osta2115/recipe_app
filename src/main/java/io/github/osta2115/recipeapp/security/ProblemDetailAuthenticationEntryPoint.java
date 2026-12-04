package io.github.osta2115.recipeapp.security;

import io.github.osta2115.recipeapp.common.DomainException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.web.servlet.HandlerExceptionResolver;
import org.springframework.web.servlet.ModelAndView;

import static io.github.osta2115.recipeapp.common.ErrorCode.AUTHENTICATION_REQUIRED;

/**
 * 401 dla niezalogowanego w formacie {@code ProblemDetail} (plan, „Obsługa błędów API”).
 * <p>
 * Błąd powstaje w filtrach, przed {@code DispatcherServlet}, więc {@code @RestControllerAdvice} sam go nie zobaczy.
 * Przekazanie {@link DomainException} do {@link HandlerExceptionResolver} kieruje go do tego samego advice co błędy
 * z kontrolerów – format budowany w jednym miejscu, a {@code common} nie zależy od Spring Security.
 * Komunikat wyjątku Spring Security celowo pomijamy (bez szczegółów technicznych w odpowiedzi).
 */
@RequiredArgsConstructor
class ProblemDetailAuthenticationEntryPoint implements AuthenticationEntryPoint {

    private final HandlerExceptionResolver handlerExceptionResolver;

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException authException) {
        ModelAndView resolved = handlerExceptionResolver.resolveException(request, response, null, new DomainException(AUTHENTICATION_REQUIRED));
        if (resolved == null && !response.isCommitted()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        }
    }
}
