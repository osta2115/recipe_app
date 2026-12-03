package io.github.osta2115.recipeapp.user;

import java.util.UUID;

record UserRegistrationResponse(String username,
                                UUID uuid) {
    static UserRegistrationResponse from(User user) {
        return new UserRegistrationResponse(user.getUsername(), user.getUuid());
    }
}
