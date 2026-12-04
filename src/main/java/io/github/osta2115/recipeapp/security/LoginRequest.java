package io.github.osta2115.recipeapp.security;

import jakarta.validation.constraints.NotBlank;

import java.util.Locale;

record LoginRequest(@NotBlank String email, @NotBlank String password) {
    LoginRequest {
        if (email != null) {
            email = email.strip()
                         .toLowerCase(Locale.ROOT);
        }
    }

    @Override
    public String toString() {
        return "LoginRequest{" +
               "email='" + email + '\'' +
               '}';
    }
}
