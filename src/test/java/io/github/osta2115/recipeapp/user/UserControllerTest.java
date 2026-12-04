package io.github.osta2115.recipeapp.user;

import io.github.osta2115.recipeapp.common.DomainException;
import io.github.osta2115.recipeapp.common.ErrorCode;
import io.github.osta2115.recipeapp.security.WebSecurityConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.stream.Stream;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Slice warstwy webowej: kontroler + prawdziwe reguły security ({@link WebSecurityConfig}), serwis zamockowany.
 */
@WebMvcTest(UserController.class)
@Import(WebSecurityConfig.class)
class UserControllerTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    UserService userService;

    @MockitoBean
    UserDetailsService userDetailsService;

    @Test
    void shouldRegisterUserAndReturnCreated() throws Exception {
        UUID uuid = UUID.randomUUID();
        UserRegistrationRequest expectedRequest = new UserRegistrationRequest("test", "test@test.xd", "essssssssssaa  xd");
        given(userService.register(expectedRequest)).willReturn(new UserRegistrationResponse("test", uuid));

        mockMvc.perform(post("/api/auth/register")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson("test", "test@test.xd", "essssssssssaa  xd")))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.username").value("test"))
               .andExpect(jsonPath("$.uuid").value(uuid.toString()))
               .andExpect(jsonPath("$.password").doesNotExist())
               .andExpect(jsonPath("$.email").doesNotExist());
    }

    @Test
    void shouldPassNormalizedRequestToService() throws Exception {
        UserRegistrationRequest normalizedRequest = new UserRegistrationRequest("test", "test@test.xd", "essssssssssaa  xd");
        given(userService.register(normalizedRequest)).willReturn(new UserRegistrationResponse("test", UUID.randomUUID()));

        mockMvc.perform(post("/api/auth/register")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson(" test ", "Test@Test.XD", "essssssssssaa  xd")))
               .andExpect(status().isCreated())
               .andExpect(jsonPath("$.username").value("test"));
    }

    @ParameterizedTest
    @EnumSource(value = ErrorCode.class, names = {"USERNAME_TAKEN", "EMAIL_TAKEN"})
    void shouldReturnConflictWhenUsernameOrEmailTaken(ErrorCode errorCode) throws Exception {
        UserRegistrationRequest expectedRequest = new UserRegistrationRequest("test", "test@test.xd", "essssssssssaa  xd");
        given(userService.register(expectedRequest)).willThrow(new DomainException(errorCode));

        mockMvc.perform(post("/api/auth/register")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson("test", "test@test.xd", "essssssssssaa  xd")))
               .andExpect(status().isConflict())
               .andExpect(jsonPath("$.errorCode").value(errorCode.name()));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void shouldReturnBadRequestForInvalidField(String description, String requestJson, String invalidField) throws Exception {
        mockMvc.perform(post("/api/auth/register")
                                .with(csrf())
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson))
               .andExpect(status().isBadRequest())
               .andExpect(jsonPath("$.errorCode").value("VALIDATION_FAILED"))
               .andExpect(jsonPath("$.errors", hasSize(1)))
               .andExpect(jsonPath("$.errors[0].field").value(invalidField));

        verifyNoInteractions(userService);
    }

    static Stream<Arguments> invalidRequests() {
        return Stream.of(
                Arguments.of("username missing", requestJson(null, "test@test.xd", "essssssssssaa  xd"), "username"),
                Arguments.of("username too short", requestJson("ab", "test@test.xd", "essssssssssaa  xd"), "username"),
                Arguments.of("email blank", requestJson("test", "", "essssssssssaa  xd"), "email"),
                Arguments.of("email malformed", requestJson("test", "not-an-email", "essssssssssaa  xd"), "email"),
                Arguments.of("password missing", requestJson("test", "test@test.xd", null), "password"),
                Arguments.of("password too short", requestJson("test", "test@test.xd", "short"), "password")
        );
    }

    @Test
    void shouldRejectRequestWithoutCsrfToken() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(requestJson("test", "test@test.xd", "essssssssssaa  xd")))
               .andExpect(status().isForbidden())
               .andExpect(jsonPath("$.errorCode").value("INVALID_CSRF_TOKEN"));

        verifyNoInteractions(userService);
    }

    private static String requestJson(String username, String email, String password) {
        return """
               {
                 "username": %s,
                 "email": %s,
                 "password": %s
               }
               """.formatted(jsonString(username), jsonString(email), jsonString(password));
    }

    private static String jsonString(String value) {
        return value == null ? "null" : "\"" + value + "\"";
    }
}
