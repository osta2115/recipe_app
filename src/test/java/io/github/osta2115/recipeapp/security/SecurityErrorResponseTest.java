package io.github.osta2115.recipeapp.security;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Błędy 401/403 powstające w filtrach Spring Security – w tym samym formacie {@code ProblemDetail} co błędy z kontrolerów.
 * Żądania trafiają w ścieżki bez kontrolera: odpowiedź musi wyprodukować sam łańcuch filtrów.
 */
@WebMvcTest(CsrfController.class)
@Import(WebSecurityConfig.class)
class SecurityErrorResponseTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserDetailsService userDetailsService;

    @Test
    void shouldReturnProblemDetailWhenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/users/anything"))
               .andExpect(status().isUnauthorized())
               .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
               .andExpect(jsonPath("$.status").value(401))
               .andExpect(jsonPath("$.errorCode").value("AUTHENTICATION_REQUIRED"))
               .andExpect(jsonPath("$.detail").value("Authentication required"));
    }

    @Test
    void shouldReturnAccessDeniedWhenAuthenticatedUserRequestsDeniedPath() throws Exception {
        mockMvc.perform(get("/outside-api")
                                .with(user("test")))
               .andExpect(status().isForbidden())
               .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
               .andExpect(jsonPath("$.status").value(403))
               .andExpect(jsonPath("$.errorCode").value("ACCESS_DENIED"))
               .andExpect(jsonPath("$.detail").value("Access denied"));
    }

    @Test
    void shouldReturnInvalidCsrfTokenWhenTokenMissing() throws Exception {
        mockMvc.perform(post("/api/anything")
                                .with(user("test")))
               .andExpect(status().isForbidden())
               .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
               .andExpect(jsonPath("$.status").value(403))
               .andExpect(jsonPath("$.errorCode").value("INVALID_CSRF_TOKEN"))
               .andExpect(jsonPath("$.detail").value("Invalid or missing CSRF token"));
    }

    /**
     * Prawdziwe cookie + niepasujący nagłówek zamiast {@code csrf().useInvalidToken()}: post-processor {@code csrf()}
     * na stałe podmienia repozytorium tokenów we współdzielonym {@code CsrfFilter}, co psuje inne klasy testowe
     * z tym samym kontekstem (np. {@code CsrfControllerTest} przestaje dostawać cookie {@code XSRF-TOKEN}).
     */
    @Test
    void shouldReturnInvalidCsrfTokenWhenTokenWrong() throws Exception {
        mockMvc.perform(post("/api/anything")
                                .with(user("test"))
                                .cookie(new Cookie("XSRF-TOKEN", "token-in-cookie"))
                                .header("X-XSRF-TOKEN", "different-token"))
               .andExpect(status().isForbidden())
               .andExpect(jsonPath("$.status").value(403))
               .andExpect(jsonPath("$.errorCode").value("INVALID_CSRF_TOKEN"));
    }
}
