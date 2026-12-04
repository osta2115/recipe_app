package io.github.osta2115.recipeapp.common;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Advice testowany przez kontroler testowy, który rzuca poszczególne rodzaje wyjątków.
 * Security z autokonfiguracji (wszystko wymaga logowania + CSRF) – stąd {@code @WithMockUser} i {@code csrf()}.
 */
@WebMvcTest(GlobalExceptionHandlerTest.TestController.class)
@Import(GlobalExceptionHandlerTest.TestController.class)
@WithMockUser
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldMapDomainExceptionToStatusFromErrorType() throws Exception {
        mockMvc.perform(get("/test/domain"))
               .andExpect(status().isConflict())
               .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
               .andExpect(jsonPath("$.errorCode").value("USERNAME_TAKEN"))
               .andExpect(jsonPath("$.detail").value(ErrorCode.USERNAME_TAKEN.getMessage()));
    }

    @Test
    void shouldReturnFieldErrorsForInvalidRequestBody() throws Exception {
        mockMvc.perform(post("/test/validation")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                         {"name": ""}
                                         """))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("$.errors[0].field").value("name"))
               .andExpect(jsonPath("$.errors[0].message").value("name is required"));
    }

    @Test
    void shouldUseEnglishDefaultMessagesRegardlessOfAcceptLanguage() throws Exception {
        mockMvc.perform(post("/test/default-message")
                                .with(csrf())
                                .header("Accept-Language", "pl")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}"))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.errors[0].message").value("must not be null"));
    }

    @Test
    void shouldHideDetailsOfUnexpectedException() throws Exception {
        mockMvc.perform(get("/test/unexpected"))
               .andExpect(status().isInternalServerError())
               .andExpect(jsonPath("$.errorCode").value("INTERNAL_ERROR"))
               .andExpect(jsonPath("$.detail").value(ErrorCode.INTERNAL_ERROR.getMessage()))
               .andExpect(content().string(not(containsString("secret"))));
    }

    @RestController
    static class TestController {

        @GetMapping("/test/domain")
        void domain() {
            throw new DomainException(ErrorCode.USERNAME_TAKEN);
        }

        @PostMapping("/test/validation")
        void validation(@RequestBody @Valid TestRequest request) {
        }

        @PostMapping("/test/default-message")
        void defaultMessage(@RequestBody @Valid DefaultMessageRequest request) {
        }

        @GetMapping("/test/unexpected")
        void unexpected() {
            throw new IllegalStateException("secret connection string");
        }
    }

    record TestRequest(@NotBlank(message = "name is required") String name) {
    }

    // Bez własnego komunikatu – Hibernate Validator bierze domyślny tekst w języku z locale.
    record DefaultMessageRequest(@NotNull String name) {
    }
}
