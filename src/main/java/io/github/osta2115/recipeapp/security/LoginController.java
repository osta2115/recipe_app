package io.github.osta2115.recipeapp.security;

import io.github.osta2115.recipeapp.common.DomainException;
import io.github.osta2115.recipeapp.user.AuthenticatedUser;
import io.github.osta2115.recipeapp.user.CurrentUserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import static io.github.osta2115.recipeapp.common.ErrorCode.INVALID_CREDENTIALS;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
class LoginController {

    private final AuthenticationManager authenticationManager;
    private final SessionAuthenticationStrategy sessionAuthenticationStrategy;
    private final SecurityContextRepository securityContextRepository;
    private final SecurityContextHolderStrategy securityContextHolderStrategy = SecurityContextHolder.getContextHolderStrategy();

    @PostMapping("/login")
    public CurrentUserResponse login(@RequestBody @Valid LoginRequest loginRequest, HttpServletRequest request, HttpServletResponse response) {
        UsernamePasswordAuthenticationToken authenticationRequest = UsernamePasswordAuthenticationToken.unauthenticated(loginRequest.email(), loginRequest.password());
        Authentication authenticationResponse;

        try {
            authenticationResponse = authenticationManager.authenticate(authenticationRequest);
        } catch (BadCredentialsException _) {
            throw new DomainException(INVALID_CREDENTIALS);
        }

        if (!(authenticationResponse.getPrincipal() instanceof AuthenticatedUser authenticatedUser)) {
            throw new IllegalStateException("Unexpected principal type after authentication");
        }

        sessionAuthenticationStrategy.onAuthentication(authenticationResponse, request, response);
        issueNewCsrfToken(request);

        SecurityContext context = securityContextHolderStrategy.createEmptyContext();
        context.setAuthentication(authenticationResponse);
        securityContextHolderStrategy.setContext(context);
        securityContextRepository.saveContext(context, request, response);

        return CurrentUserResponse.from(authenticatedUser);
    }

    /**
     * Strategia CSRF usunęła stary token i podstawiła w atrybucie żądania nowy, ładowany leniwie – cookie powstaje
     * dopiero przy odczycie. Odczyt tutaj sprawia, że nowe {@code XSRF-TOKEN} trafia do odpowiedzi logowania (plan v0.28).
     * Atrybut trzeba czytać po strategii – parametr {@code CsrfToken} metody kontrolera to jeszcze token sprzed logowania.
     */
    private static void issueNewCsrfToken(HttpServletRequest request) {
        if (request.getAttribute(CsrfToken.class.getName()) instanceof CsrfToken csrfToken) {
            csrfToken.getToken();
        }
    }
}
