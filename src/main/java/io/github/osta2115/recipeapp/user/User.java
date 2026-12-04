package io.github.osta2115.recipeapp.user;

import io.github.osta2115.recipeapp.common.UuidV7;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import static io.github.osta2115.recipeapp.user.UserRole.ADMIN;
import static io.github.osta2115.recipeapp.user.UserRole.USER;

@Entity
@Getter
@Table(name = "users")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class User {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE)
    @SequenceGenerator(sequenceName = "users_id_seq")
    @Column(name = "id")
    private Long id;

    @Column(name = "uuid", unique = true, nullable = false, updatable = false)
    private UUID uuid;

    @Column(name = "created_at")
    private Instant createdAt;

    @Column(name = "username")
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(name = "role")
    private UserRole role;

    @Column(name = "email")
    private String email;

    @Column(name = "password_hash")
    private String passwordHash;

    private User(Instant createdAt, String username, UserRole role, String email, String passwordHash) {
        this.uuid = UuidV7.generate();
        this.createdAt = createdAt;
        this.username = username;
        this.role = role;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    static User createAdmin(Instant createdAt, String username, String email, String passwordHash) {
        return new User(createdAt, username, ADMIN, email, passwordHash);
    }

    static User createUser(Instant createdAt, String username, String email, String passwordHash) {
        return new User(createdAt, username, USER, email, passwordHash);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof User user)) {
            return false;
        }
        return Objects.equals(uuid, user.uuid);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(uuid);
    }

    @Override
    public String toString() {
        return "User{" +
               "username='" + username + '\'' +
               ", createdAt=" + createdAt +
               ", uuid=" + uuid +
               ", id=" + id +
               '}';
    }
}
