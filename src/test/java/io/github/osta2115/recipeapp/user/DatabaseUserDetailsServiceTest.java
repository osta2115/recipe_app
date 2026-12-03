package io.github.osta2115.recipeapp.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.mockito.BDDMockito.given;

@ExtendWith(MockitoExtension.class)
class DatabaseUserDetailsServiceTest {

    @Mock
    private UserRepository repository;

    private DatabaseUserDetailsService userDetailsService;

    @BeforeEach
    void setUp() {
        userDetailsService = new DatabaseUserDetailsService(repository);
    }

    @Test
    void shouldLoadUserByEmail() {
        User user = AuthenticatedUserFixtures.user("test", "test@test.xd", "{bcrypt}hash");
        given(repository.findByEmailIgnoreCase("Test@Test.XD")).willReturn(Optional.of(user));

        UserDetails userDetails = userDetailsService.loadUserByUsername("Test@Test.XD");

        assertThat(userDetails).isInstanceOfSatisfying(AuthenticatedUser.class, authenticatedUser -> {
            assertThat(authenticatedUser.getUuid()).isEqualTo(user.getUuid());
            assertThat(authenticatedUser.getUsername()).isEqualTo("test@test.xd");
            assertThat(authenticatedUser.getPassword()).isEqualTo("{bcrypt}hash");
        });
    }

    @Test
    void shouldThrowUsernameNotFoundWhenEmailUnknown() {
        given(repository.findByEmailIgnoreCase("unknown@test.xd")).willReturn(Optional.empty());

        assertThatExceptionOfType(UsernameNotFoundException.class)
                .isThrownBy(() -> userDetailsService.loadUserByUsername("unknown@test.xd"));
    }
}
