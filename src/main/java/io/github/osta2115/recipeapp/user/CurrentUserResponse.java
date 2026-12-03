package io.github.osta2115.recipeapp.user;

import java.util.UUID;


public record CurrentUserResponse(UUID uuid, String username, String email, UserRole role) {

    public static CurrentUserResponse from(AuthenticatedUser user) {
        return new CurrentUserResponse(user.getUuid(), user.getNickname(), user.getEmail(), user.getRole());
    }
}
