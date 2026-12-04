package io.github.osta2115.recipeapp.user;

import io.github.osta2115.recipeapp.common.DomainException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

import static io.github.osta2115.recipeapp.common.ErrorCode.EMAIL_TAKEN;
import static io.github.osta2115.recipeapp.common.ErrorCode.USERNAME_TAKEN;
import static io.github.osta2115.recipeapp.user.UserRole.ADMIN;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private final Clock clock;
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    void registerFirstAdmin(UserRegistrationRequest adminRequest) {
        String email = adminRequest.email();
        String username = adminRequest.username();
        boolean exists = repository.existsByRole(ADMIN);
        log.info("Register first Admin with username: {}", username);

        if (exists) {
            log.info("First Admin already exists");
            return;
        }

        rejectTakenUsernameOrEmail(username, email);

        String passwordHash = passwordEncoder.encode(adminRequest.password());
        User userAdmin = User.createAdmin(Instant.now(clock), username, email, passwordHash);
        repository.save(userAdmin);
    }

    @Transactional
    UserRegistrationResponse register(UserRegistrationRequest request) {
        String email = request.email();
        String username = request.username();

        rejectTakenUsernameOrEmail(username, email);

        String passwordHash = passwordEncoder.encode(request.password());
        User user = User.createUser(Instant.now(clock), username, email, passwordHash);
        repository.save(user);
        return UserRegistrationResponse.from(user);
    }

    private void rejectTakenUsernameOrEmail(String username, String email) {
        boolean existsByUsername = repository.existsByUsernameIgnoreCase(username);
        boolean existsByEmail = repository.existsByEmailIgnoreCase(email);

        if (existsByUsername) {
            log.info("User: {} already exists by username", username);
            throw new DomainException(USERNAME_TAKEN);
        }

        if (existsByEmail) {
            log.info("User: {} already exists by email", username);
            throw new DomainException(EMAIL_TAKEN);
        }
    }
}
