package io.github.osta2115.recipeapp.user;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class AdminInitializationRunnerTest {

    private static final String PASSWORD = "essssssssssaa  xd";

    private static ValidatorFactory factory;
    private static Validator validator;

    @Mock
    private UserService userService;

    @BeforeAll
    static void setUpValidator() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void closeValidator() {
        factory.close();
    }

    @Test
    void shouldRegisterAdminWhenFullyConfigured() {
        run(new AdminProperties(" Admin@Test.XD ", PASSWORD, " admin "));

        ArgumentCaptor<UserRegistrationRequest> captor = ArgumentCaptor.forClass(UserRegistrationRequest.class);
        verify(userService).registerInitialAdmin(captor.capture());
        assertThat(captor.getValue()
                         .email()).isEqualTo("admin@test.xd");
        assertThat(captor.getValue()
                         .username()).isEqualTo("admin");
        assertThat(captor.getValue()
                         .password()).isEqualTo(PASSWORD);
    }

    @Test
    void shouldSkipWhenNotConfigured() {
        run(new AdminProperties(null, null, null));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldSkipWhenAllValuesBlank() {
        run(new AdminProperties("", " ", ""));

        verifyNoInteractions(userService);
    }

    @Test
    void shouldFailWhenPartiallyConfigured() {
        assertThatIllegalStateException()
                .isThrownBy(() -> run(new AdminProperties("admin@test.xd", null, "admin")))
                .withMessageContaining("password");

        verifyNoInteractions(userService);
    }

    @Test
    void shouldFailWhenPasswordTooShort() {
        assertThatIllegalStateException()
                .isThrownBy(() -> run(new AdminProperties("admin@test.xd", "too-short", "admin")))
                .withMessageContaining("password must be at least 12 characters long")
                .withMessageNotContaining("too-short");

        verifyNoInteractions(userService);
    }

    @Test
    void shouldFailWhenEmailMalformed() {
        assertThatIllegalStateException()
                .isThrownBy(() -> run(new AdminProperties("not-an-email", PASSWORD, "admin")))
                .withMessageContaining("email");

        verifyNoInteractions(userService);
    }

    private void run(AdminProperties properties) {
        new AdminInitializationRunner(validator, userService, properties).run(new DefaultApplicationArguments());
    }
}
