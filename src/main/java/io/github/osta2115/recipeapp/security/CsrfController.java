package io.github.osta2115.recipeapp.security;

import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Wydaje token CSRF dla frontendu (SPA). Frontend woła ten endpoint przy starcie, żeby dostać cookie
 * {@code XSRF-TOKEN}, które potem odsyła w nagłówku {@code X-XSRF-TOKEN}.
 * <p>
 * Potrzebne, bo Spring Security ładuje token leniwie – bez odczytu w trakcie żądania cookie nie powstaje
 * (szczegóły: {@code docs/notes.md}, sekcja „CSRF”).
 */
@RestController
class CsrfController {

    @GetMapping("/api/auth/csrf")
    ResponseEntity<Void> csrf(CsrfToken csrfToken) {
        csrfToken.getToken();
        return ResponseEntity.noContent().build();
    }
}
