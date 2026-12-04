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
    void registerInitialAdmin(UserRegistrationRequest adminRequest) {
        if (repository.existsByRole(ADMIN)) {
            log.info("Admin already exists - skipping initial admin creation");
            return;
        }

        String email = adminRequest.email();
        String username = adminRequest.username();
        rejectTakenUsernameOrEmail(username, email);

        String passwordHash = passwordEncoder.encode(adminRequest.password());
        User admin = User.createAdmin(Instant.now(clock), username, email, passwordHash);
        repository.save(admin);
        log.info("Initial admin registered: uuid={}, username={}", admin.getUuid(), username);
    }

    @Transactional
    UserRegistrationResponse register(UserRegistrationRequest request) {
        String email = request.email();
        String username = request.username();

        rejectTakenUsernameOrEmail(username, email);

        String passwordHash = passwordEncoder.encode(request.password());
        User user = User.createUser(Instant.now(clock), username, email, passwordHash);
        repository.save(user);
        log.info("User registered: uuid={}, username={}", user.getUuid(), username);
        return UserRegistrationResponse.from(user);
    }

    private void rejectTakenUsernameOrEmail(String username, String email) {
        boolean existsByUsername = repository.existsByUsernameIgnoreCase(username);
        boolean existsByEmail = repository.existsByEmailIgnoreCase(email);

        if (existsByUsername) {
            log.info("Registration rejected: username already taken (username: {})", username);
            throw new DomainException(USERNAME_TAKEN);
        }

        if (existsByEmail) {
            log.info("Registration rejected: email already taken (username: {})", username);
            throw new DomainException(EMAIL_TAKEN);
        }
    }
}
