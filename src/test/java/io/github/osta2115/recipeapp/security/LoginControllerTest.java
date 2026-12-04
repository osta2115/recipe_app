package io.github.osta2115.recipeapp.security;

import io.github.osta2115.recipeapp.user.AuthenticatedUser;
import io.github.osta2115.recipeapp.user.AuthenticatedUserFixtures;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.util.ObjectUtils;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.web.context.HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Slice warstwy webowej: kontroler + prawdziwe reguły security ({@link WebSecurityConfig}).
 * Wylogowanie obsługuje {@code LogoutFilter} (nie kontroler), ale slice ładuje filtry z tej samej konfiguracji, więc jego testy też są tutaj.
 * Zamockowany jest tylko {@link UserDetailsService} – {@code AuthenticationManager} i {@code PasswordEncoder} są prawdziwe,
 * więc testy sprawdzają faktyczną weryfikację hasła.
 * Token CSRF wysyłany helperem {@link #csrfToken()}, nie {@code csrf()} – powód w jego javadocu.
 */
@WebMvcTest(LoginController.class)
@Import(WebSecurityConfig.class)
class LoginControllerTest {

    private static final String EMAIL = "test@test.xd";
    private static final String PASSWORD = "correct horse battery staple";
    private static final String CSRF_COOKIE = "XSRF-TOKEN";
    private static final String CSRF_HEADER = "X-XSRF-TOKEN";
    private static final String DEFAULT_CSRF_TOKEN = "test-csrf-token";

    @Autowired
    MockMvc mockMvc;

    @Autowired
    PasswordEncoder passwordEncoder;

    @MockitoBean
    UserDetailsService userDetailsService;

    @Test
    void shouldReturnCurrentUserWhenCredentialsValid() throws Exception {
        givenRegisteredUser();

        mockMvc.perform(post("/api/auth/login")
                                .with(csrfToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson(EMAIL, PASSWORD)))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.uuid").isNotEmpty())
               .andExpect(jsonPath("$.username").value("test"))
               .andExpect(jsonPath("$.email").value(EMAIL))
               .andExpect(jsonPath("$.role").value("USER"))
               .andExpect(jsonPath("$.password").doesNotExist())
               .andExpect(jsonPath("$.nickname").doesNotExist());
    }

    @Test
    void shouldReturnUnauthorizedWhenPasswordWrong() throws Exception {
        givenRegisteredUser();

        mockMvc.perform(post("/api/auth/login")
                                .with(csrfToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson(EMAIL, "wrong password here")))
               .andExpect(status().isUnauthorized())
               .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"))
               .andExpect(jsonPath("$.detail").value("Bad credentials"));
    }

    @Test
    void shouldReturnSameErrorWhenEmailUnknown() throws Exception {
        given(userDetailsService.loadUserByUsername(anyString())).willThrow(new UsernameNotFoundException("User not found"));

        mockMvc.perform(post("/api/auth/login")
                                .with(csrfToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson("unknown@test.xd", PASSWORD)))
               .andExpect(status().isUnauthorized())
               .andExpect(jsonPath("$.errorCode").value("INVALID_CREDENTIALS"))
               .andExpect(jsonPath("$.detail").value("Bad credentials"));
    }

    @Test
    void shouldReturnBadRequestWhenEmailBlank() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                                .with(csrfToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson("", PASSWORD)))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("$.errors[0].field").value("email"));

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldRejectLoginWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson(EMAIL, PASSWORD)))
               .andExpect(status().isForbidden())
               .andExpect(jsonPath("$.errorCode").value("INVALID_CSRF_TOKEN"));

        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldSaveSecurityContextInSession() throws Exception {
        givenRegisteredUser();

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                                                   .with(csrfToken())
                                                   .contentType(MediaType.APPLICATION_JSON)
                                                   .content(requestJson(EMAIL, PASSWORD)))
                                  .andExpect(status().isOk())
                                  .andReturn();

        assertThat(result.getRequest().getSession(false)).isNotNull();
        Object attribute = result.getRequest().getSession(false).getAttribute(SPRING_SECURITY_CONTEXT_KEY);
        assertThat(attribute).isInstanceOfSatisfying(SecurityContext.class,
                                                     context -> assertThat(context.getAuthentication().getName()).isEqualTo(EMAIL));
    }

    @Test
    void shouldChangeSessionIdAfterLogin() throws Exception {
        givenRegisteredUser();
        MockHttpSession session = new MockHttpSession();
        String sessionIdBeforeLogin = session.getId();

        mockMvc.perform(post("/api/auth/login")
                                .session(session)
                                // Jak przeglądarka z cookie JSESSIONID – bez tego isRequestedSessionIdValid() = false
                                // i ChangeSessionIdAuthenticationStrategy nie zmienia ID.
                                .with(request -> {
                                    request.setRequestedSessionId(session.getId());
                                    return request;
                                })
                                .with(csrfToken())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson(EMAIL, PASSWORD)))
               .andExpect(status().isOk());

        assertThat(session.getId()).isNotEqualTo(sessionIdBeforeLogin);
    }

    @Test
    void shouldIssueNewCsrfTokenAfterLogin() throws Exception {
        givenRegisteredUser();
        String tokenBeforeLogin = "token-before-login";

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                                                   .with(csrfToken(tokenBeforeLogin))
                                                   .contentType(MediaType.APPLICATION_JSON)
                                                   .content(requestJson(EMAIL, PASSWORD)))
                                  .andExpect(status().isOk())
                                  .andReturn();

        Cookie[] csrfCookies = csrfCookies(result);

        assertThat(csrfCookies)
                .as("stary token usunięty")
                .anySatisfy(cookie -> assertThat(cookie.getMaxAge()).isZero());
        assertThat(csrfCookies)
                .as("nowy token w odpowiedzi logowania")
                .anySatisfy(cookie -> {
                    assertThat(cookie.getMaxAge()).isNotZero();
                    assertThat(cookie.getValue()).isNotBlank().isNotEqualTo(tokenBeforeLogin);
                });
    }

    @Test
    void shouldReturnNoContentAndDeleteSessionCookieWhenLoggedOut() throws Exception {
        mockMvc.perform(post("/api/auth/logout")
                                .with(user(loggedInUser()))
                                .with(csrfToken()))
               .andExpect(status().isNoContent())
               .andExpect(content().string(""))
               .andExpect(cookie().maxAge("JSESSIONID", 0));
    }

    @Test
    void shouldInvalidateSessionOnLogout() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/api/auth/logout")
                                .session(session)
                                .with(user(loggedInUser()))
                                .with(csrfToken()))
               .andExpect(status().isNoContent());

        assertThat(session.isInvalid()).isTrue();
    }

    @Test
    void shouldRejectLogoutWithoutCsrfToken() throws Exception {
        MockHttpSession session = new MockHttpSession();

        mockMvc.perform(post("/api/auth/logout")
                                .session(session)
                                .with(user(loggedInUser())))
               .andExpect(status().isForbidden())
               .andExpect(jsonPath("$.errorCode").value("INVALID_CSRF_TOKEN"));

        assertThat(session.isInvalid()).isFalse();
    }

    @Test
    void shouldReturnNoContentWhenLoggingOutWithoutSession() throws Exception {
        mockMvc.perform(post("/api/auth/logout")
                                .with(csrfToken()))
               .andExpect(status().isNoContent());
    }

    @Test
    void shouldIssueNewCsrfTokenAfterLogout() throws Exception {
        String tokenBeforeLogout = "token-before-logout";

        MvcResult result = mockMvc.perform(post("/api/auth/logout")
                                                   .with(user(loggedInUser()))
                                                   .with(csrfToken(tokenBeforeLogout)))
                                  .andExpect(status().isNoContent())
                                  .andReturn();

        Cookie[] csrfCookies = csrfCookies(result);

        assertThat(csrfCookies)
                .as("stary token usunięty")
                .anySatisfy(cookie -> assertThat(cookie.getMaxAge()).isZero());
        assertThat(csrfCookies)
                .as("nowy token w odpowiedzi wylogowania")
                .anySatisfy(cookie -> {
                    assertThat(cookie.getMaxAge()).isNotZero();
                    assertThat(cookie.getValue()).isNotBlank().isNotEqualTo(tokenBeforeLogout);
                });
    }

    private void givenRegisteredUser() {
        String passwordHash = passwordEncoder.encode(PASSWORD);
        // Nowy obiekt przy każdym wywołaniu – ProviderManager czyści hasło w zwróconym principalu (eraseCredentials).
        given(userDetailsService.loadUserByUsername(EMAIL))
                .willAnswer(_ -> AuthenticatedUserFixtures.authenticatedUser("test", EMAIL, passwordHash));
    }

    private static AuthenticatedUser loggedInUser() {
        return AuthenticatedUserFixtures.authenticatedUser("test", EMAIL, "{bcrypt}hash");
    }

    private static RequestPostProcessor csrfToken() {
        return csrfToken(DEFAULT_CSRF_TOKEN);
    }

    /**
     * Token CSRF jak z przeglądarki: cookie {@code XSRF-TOKEN} + ta sama wartość w nagłówku {@code X-XSRF-TOKEN}.
     * Zamiast {@code csrf()}, który na stałe podmienia repozytorium tokenów we współdzielonym {@code CsrfFilter}
     * i wymuszał {@code @DirtiesContext} w testach sprawdzających prawdziwe cookie.
     */
    private static RequestPostProcessor csrfToken(String token) {
        return request -> {
            // setCookies zastępuje wszystkie cookie żądania – dokładamy nowe do istniejących.
            request.setCookies(ObjectUtils.addObjectToArray(request.getCookies(), new Cookie(CSRF_COOKIE, token)));
            request.addHeader(CSRF_HEADER, token);
            return request;
        };
    }

    private static Cookie[] csrfCookies(MvcResult result) {
        return Arrays.stream(result.getResponse().getCookies())
                     .filter(cookie -> CSRF_COOKIE.equals(cookie.getName()))
                     .toArray(Cookie[]::new);
    }

    private static String requestJson(String email, String password) {
        return """
               {
                 "email": "%s",
                 "password": "%s"
               }
               """.formatted(email, password);
    }
}
