package io.github.osta2115.recipeapp.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CsrfController.class)
@Import(WebSecurityConfig.class)
class CsrfControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    UserDetailsService userDetailsService;

    @Test
    void shouldIssueCsrfCookieReadableByJavaScriptWithoutLogin() throws Exception {
        mockMvc.perform(get("/api/auth/csrf"))
               .andExpect(status().isNoContent())
               .andExpect(cookie().exists("XSRF-TOKEN"))
               .andExpect(cookie().httpOnly("XSRF-TOKEN", false));
    }
}
