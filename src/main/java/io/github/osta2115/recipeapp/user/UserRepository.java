package io.github.osta2115.recipeapp.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
interface UserRepository extends JpaRepository<User, Long> {

    @Query("""
            select case when count(u) > 0 then true else false end
            from User u
            where lower(u.username) = lower(:username)
            """)
    boolean existsByUsernameIgnoreCase(String username);

    @Query("""
            select case when count(u) > 0 then true else false end
            from User u
            where lower(u.email) = lower(:email)
            """)
    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            select u
            from User u
            where lower(u.email) = lower(:email)
            """)
    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByRole(UserRole userRole);
}
