package io.github.osta2115.recipeapp.security;

import io.github.osta2115.recipeapp.base.PostgresTestcontainer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pełna ścieżka uwierzytelniania na prawdziwym serwerze (Tomcat na losowym porcie) i prawdziwej bazie:
 * csrf → rejestracja → logowanie → /me → wylogowanie → /me bez sesji.
 * <p>
 * Cookie obsługiwane ręcznie (nagłówki {@code Set-Cookie} / {@code Cookie}), bez {@code java.net.CookieManager}:
 * ten nie odsyła cookie z flagą {@code Secure} po {@code http://localhost}, więc {@code JSESSIONID} by przepadło.
 * <p>
 * Żądania idą przez HTTP w innym wątku – {@code @Transactional} na teście niczego by nie wycofał, a baza jest wspólna
 * dla całego przebiegu. Stąd unikalny e-mail i nick w każdym uruchomieniu.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuthenticationFlowIntegrationTest implements PostgresTestcontainer {

    private static final String CSRF_COOKIE = "XSRF-TOKEN";
    private static final String CSRF_HEADER = "X-XSRF-TOKEN";
    private static final String JSESSIONID = "JSESSIONID";
    private static final String PASSWORD = "essssssssssaa  xd";
    private static final ParameterizedTypeReference<Map<String, Object>> JSON_OBJECT = new ParameterizedTypeReference<>() {
    };

    @LocalServerPort
    int port;

    RestClient restClient;

    @BeforeEach
    void setUp() {
        restClient = RestClient.builder()
                               .baseUrl("http://localhost:" + port)
                               // 4xx/5xx bez wyjątku – status sprawdzamy asercją na ResponseEntity.
                               .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                               })
                               .build();
    }

    @Test
    void shouldCompleteFullAuthenticationFlow() {
        String suffix = UUID.randomUUID()
                            .toString()
                            .substring(0, 8);
        String username = "flow-" + suffix;
        String email = "flow-" + suffix + "@test.xd";

        // 1. Token CSRF – frontend woła to przy starcie aplikacji.
        ResponseEntity<Void> csrfResponse = restClient.get()
                                                      .uri("/api/auth/csrf")
                                                      .retrieve()
                                                      .toBodilessEntity();

        assertThat(csrfResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        String csrfSetCookie = lastSetCookie(csrfResponse, CSRF_COOKIE);
        assertThat(csrfSetCookie).doesNotContainIgnoringCase("HttpOnly"); // Angular musi odczytać cookie
        String tokenBeforeLogin = cookieValue(csrfSetCookie);

        // 2. Rejestracja – żądanie zmieniające stan, więc cookie + ten sam token w nagłówku.
        ResponseEntity<Map<String, Object>> registerResponse = restClient.post()
                                                                         .uri("/api/auth/register")
                                                                         .header(HttpHeaders.COOKIE, CSRF_COOKIE + "=" + tokenBeforeLogin)
                                                                         .header(CSRF_HEADER, tokenBeforeLogin)
                                                                         .contentType(MediaType.APPLICATION_JSON)
                                                                         .body(Map.of("username", username, "email", email, "password", PASSWORD))
                                                                         .retrieve()
                                                                         .toEntity(JSON_OBJECT);

        assertThat(registerResponse.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        Map<String, Object> registeredUser = registerResponse.getBody();
        assertThat(registeredUser).containsEntry("username", username)
                                  .containsKey("uuid")
                                  .doesNotContainKeys("password", "passwordHash", "email");
        String uuid = (String) registeredUser.get("uuid");

        // 3. Logowanie – nowa sesja (flagi cookie z application.yml) i nowy token CSRF (plan v0.28).
        ResponseEntity<Map<String, Object>> loginResponse = restClient.post()
                                                                      .uri("/api/auth/login")
                                                                      .header(HttpHeaders.COOKIE, CSRF_COOKIE + "=" + tokenBeforeLogin)
                                                                      .header(CSRF_HEADER, tokenBeforeLogin)
                                                                      .contentType(MediaType.APPLICATION_JSON)
                                                                      .body(Map.of("email", email, "password", PASSWORD))
                                                                      .retrieve()
                                                                      .toEntity(JSON_OBJECT);

        assertThat(loginResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        Map<String, Object> loggedUser = loginResponse.getBody();
        assertThat(loggedUser).containsEntry("username", username)
                              .containsEntry("uuid", uuid)
                              .containsEntry("email", email)
                              .containsEntry("role", "USER")
                              .doesNotContainKeys("password", "passwordHash");
        String sessionSetCookie = lastSetCookie(loginResponse, JSESSIONID);
        assertThat(sessionSetCookie).contains("HttpOnly")
                                    .contains("Secure")
                                    .contains("SameSite=Lax");
        String sessionId = cookieValue(sessionSetCookie);
        String tokenAfterLogin = cookieValue(lastSetCookie(loginResponse, CSRF_COOKIE));
        assertThat(tokenAfterLogin).isNotEqualTo(tokenBeforeLogin);

        // 4. /me z cookie sesji – sesja działa między żądaniami (GET, więc bez CSRF).
        ResponseEntity<Map<String, Object>> meResponse = restClient.get()
                                                                   .uri("/api/users/me")
                                                                   .header(HttpHeaders.COOKIE, JSESSIONID + "=" + sessionId)
                                                                   .retrieve()
                                                                   .toEntity(JSON_OBJECT);

        assertThat(meResponse.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(meResponse.getBody()).isEqualTo(loggedUser);

        // 5. Nieaktualny token w nagłówku (cookie ma już nowy) → odrzucone przez CsrfFilter, zanim zadziała LogoutFilter.
        //    Stary token w cookie i nagłówku by przeszedł – CookieCsrfTokenRepository porównuje tylko te dwie wartości.
        ResponseEntity<Map<String, Object>> rejectedLogoutResponse = restClient.post()
                                                                               .uri("/api/auth/logout")
                                                                               .header(HttpHeaders.COOKIE,
                                                                                       JSESSIONID + "=" + sessionId + "; " + CSRF_COOKIE + "=" + tokenAfterLogin)
                                                                               .header(CSRF_HEADER, tokenBeforeLogin)
                                                                               .retrieve()
                                                                               .toEntity(JSON_OBJECT);

        assertThat(rejectedLogoutResponse.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(rejectedLogoutResponse.getBody()).containsEntry("errorCode", "INVALID_CSRF_TOKEN");

        // 6. Wylogowanie – sesja unieważniona, cookie sesji skasowane, nowy token CSRF.
        //    Oba cookie w jednym nagłówku Cookie, tak jak wysyła je przeglądarka.
        ResponseEntity<Void> logoutResponse = restClient.post()
                                                        .uri("/api/auth/logout")
                                                        .header(HttpHeaders.COOKIE, JSESSIONID + "=" + sessionId + "; " + CSRF_COOKIE + "=" + tokenAfterLogin)
                                                        .header(CSRF_HEADER, tokenAfterLogin)
                                                        .retrieve()
                                                        .toBodilessEntity();

        assertThat(logoutResponse.getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        // Kasujące cookie ma pustą wartość, więc lastSetCookie go nie znajdzie. Tomcat zapisuje maxAge=0 jako Expires
        // w 1970 r., nie jako Max-Age=0 (MockMvc pokazuje Max-Age – inna serializacja). Bez asercji na Secure:
        // CookieClearingLogoutHandler ustawia je według request.isSecure(), a test idzie po http.
        assertThat(logoutResponse.getHeaders().getOrEmpty(HttpHeaders.SET_COOKIE))
                .filteredOn(header -> header.startsWith(JSESSIONID + "="))
                .singleElement()
                .asString()
                .startsWith(JSESSIONID + "=;")
                .contains("Expires=Thu, 01 Jan 1970");
        String tokenAfterLogout = cookieValue(lastSetCookie(logoutResponse, CSRF_COOKIE));
        assertThat(tokenAfterLogout).isNotEqualTo(tokenAfterLogin);

        // 7. /me ze starym cookie sesji – sesja unieważniona po stronie serwera, nie tylko skasowana w przeglądarce
        //    (ktoś, kto przechwycił JSESSIONID, nie użyje go po wylogowaniu).
        ResponseEntity<Map<String, Object>> meAfterLogoutResponse = restClient.get()
                                                                              .uri("/api/users/me")
                                                                              .header(HttpHeaders.COOKIE, JSESSIONID + "=" + sessionId)
                                                                              .retrieve()
                                                                              .toEntity(JSON_OBJECT);

        assertThat(meAfterLogoutResponse.getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        MediaType contentType = meAfterLogoutResponse.getHeaders().getContentType();
        assertThat(contentType).isNotNull();
        assertThat(contentType.isCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)).as("Content-Type: %s", contentType).isTrue();
        assertThat(meAfterLogoutResponse.getBody()).containsEntry("errorCode", "AUTHENTICATION_REQUIRED");
    }

    /**
     * Ostatni nagłówek {@code Set-Cookie} dla cookie o danej nazwie z niepustą wartością. Ostatni, bo przy rotacji
     * tokenu odpowiedź może mieć dwa: kasujący stary ({@code XSRF-TOKEN=; Max-Age=0}) i nowy.
     */
    private static String lastSetCookie(ResponseEntity<?> response, String cookieName) {
        List<String> matching = response.getHeaders()
                                        .getOrEmpty(HttpHeaders.SET_COOKIE)
                                        .stream()
                                        .filter(header -> header.startsWith(cookieName + "="))
                                        .filter(header -> !cookieValue(header).isEmpty())
                                        .toList();
        assertThat(matching).as("Set-Cookie: %s", cookieName)
                            .isNotEmpty();
        return matching.getLast();
    }

    /**
     * Wartość z surowego nagłówka {@code Set-Cookie}: {@code NAME=value; Path=/; HttpOnly} → {@code value}.
     */
    private static String cookieValue(String setCookieHeader) {
        String nameAndValue = setCookieHeader.split(";", 2)[0];
        return nameAndValue.substring(nameAndValue.indexOf('=') + 1);
    }
}
