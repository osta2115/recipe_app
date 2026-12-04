package io.github.osta2115.recipeapp.user;

import io.github.osta2115.recipeapp.common.DomainException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static io.github.osta2115.recipeapp.common.ErrorCode.EMAIL_TAKEN;
import static io.github.osta2115.recipeapp.common.ErrorCode.USERNAME_TAKEN;
import static io.github.osta2115.recipeapp.user.UserRole.ADMIN;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-03T10:15:30.123456Z");
    private static final UserRegistrationRequest REQUEST = new UserRegistrationRequest("test", "test@test.xd", "essssssssssaa  xd");

    @Mock
    private UserRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(Clock.fixed(NOW, ZoneOffset.UTC), repository, passwordEncoder);
    }

    @Test
    void shouldSaveNewUserWithHashedPassword() {
        given(passwordEncoder.encode("essssssssssaa  xd")).willReturn("{bcrypt}hash");

        UserRegistrationResponse response = userService.register(REQUEST);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getUsername()).isEqualTo("test");
        assertThat(saved.getEmail()).isEqualTo("test@test.xd");
        assertThat(saved.getPasswordHash()).isEqualTo("{bcrypt}hash");
        assertThat(saved.getRole()).isEqualTo(UserRole.USER);
        assertThat(saved.getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getUuid()).isNotNull();

        assertThat(response.username()).isEqualTo("test");
        assertThat(response.uuid()).isEqualTo(saved.getUuid());
    }

    @Test
    void shouldRejectTakenUsername() {
        given(repository.existsByUsernameIgnoreCase("test")).willReturn(true);

        assertThatExceptionOfType(DomainException.class)
                .isThrownBy(() -> userService.register(REQUEST))
                .satisfies(exception -> assertThat(exception.getErrorCode()).isEqualTo(USERNAME_TAKEN));

        verify(repository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void shouldRejectTakenEmail() {
        given(repository.existsByEmailIgnoreCase("test@test.xd")).willReturn(true);

        assertThatExceptionOfType(DomainException.class)
                .isThrownBy(() -> userService.register(REQUEST))
                .satisfies(exception -> assertThat(exception.getErrorCode()).isEqualTo(EMAIL_TAKEN));

        verify(repository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void shouldSaveInitialAdminWithHashedPassword() {
        given(repository.existsByRole(ADMIN)).willReturn(false);
        given(passwordEncoder.encode("essssssssssaa  xd")).willReturn("{bcrypt}hash");

        userService.registerInitialAdmin(REQUEST);

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(repository).save(captor.capture());
        User saved = captor.getValue();

        assertThat(saved.getRole()).isEqualTo(ADMIN);
        assertThat(saved.getUsername()).isEqualTo("test");
        assertThat(saved.getEmail()).isEqualTo("test@test.xd");
        assertThat(saved.getPasswordHash()).isEqualTo("{bcrypt}hash");
        assertThat(saved.getCreatedAt()).isEqualTo(NOW);
        assertThat(saved.getUuid()).isNotNull();
    }

    @Test
    void shouldSkipInitialAdminWhenAdminAlreadyExists() {
        given(repository.existsByRole(ADMIN)).willReturn(true);

        userService.registerInitialAdmin(REQUEST);

        verify(repository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void shouldRejectInitialAdminWhenUsernameTaken() {
        given(repository.existsByRole(ADMIN)).willReturn(false);
        given(repository.existsByUsernameIgnoreCase("test")).willReturn(true);

        assertThatExceptionOfType(DomainException.class)
                .isThrownBy(() -> userService.registerInitialAdmin(REQUEST))
                .satisfies(exception -> assertThat(exception.getErrorCode()).isEqualTo(USERNAME_TAKEN));

        verify(repository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }

    @Test
    void shouldRejectInitialAdminWhenEmailTaken() {
        given(repository.existsByRole(ADMIN)).willReturn(false);
        given(repository.existsByEmailIgnoreCase("test@test.xd")).willReturn(true);

        assertThatExceptionOfType(DomainException.class)
                .isThrownBy(() -> userService.registerInitialAdmin(REQUEST))
                .satisfies(exception -> assertThat(exception.getErrorCode()).isEqualTo(EMAIL_TAKEN));

        verify(repository, never()).save(any());
        verifyNoInteractions(passwordEncoder);
    }
}
