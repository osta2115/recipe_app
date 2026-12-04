package io.github.osta2115.recipeapp.user;

import io.github.osta2115.recipeapp.security.WebSecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CurrentUserController.class)
@Import(WebSecurityConfig.class)
class CurrentUserControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserDetailsService userDetailsService;

    @Test
    void shouldReturnCurrentUserWhenAuthenticated() throws Exception {
        AuthenticatedUser authenticatedUser = AuthenticatedUserFixtures.authenticatedUser("test", "test@test.xd", "{bcrypt}hash");

        mockMvc.perform(get("/api/users/me")
                                .with(user(authenticatedUser)))
               .andExpect(status().isOk())
               .andExpect(jsonPath("$.uuid").value(authenticatedUser.getUuid().toString()))
               .andExpect(jsonPath("$.username").value("test"))
               .andExpect(jsonPath("$.email").value("test@test.xd"))
               .andExpect(jsonPath("$.role").value("USER"));
    }

    @Test
    void shouldReturnUnauthorizedWhenNotAuthenticated() throws Exception {
        mockMvc.perform(get("/api/users/me"))
               .andExpect(status().isUnauthorized())
               .andExpect(jsonPath("$.errorCode").value("AUTHENTICATION_REQUIRED"));
    }
}