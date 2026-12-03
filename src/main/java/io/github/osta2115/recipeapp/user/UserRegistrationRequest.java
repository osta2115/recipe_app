package io.github.osta2115.recipeapp.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Locale;

record UserRegistrationRequest(@NotNull @Size(min = 3, max = 30, message = "username must have length between 3 and 30 characters") String username,
                               @NotBlank @Email @Size(max = 255) String email,
                               @NotBlank @ValidPassword String password) {

    UserRegistrationRequest {
        if (username != null) {
            username = username.strip();
        }

        if (email != null) {
            email = email.strip().toLowerCase(Locale.ROOT);
        }
    }

    @Override
    public String toString() {
        return "UserRegistrationRequest{" +
               "username='" + username + '\'' +
               ", email='" + email + '\'' +
               '}';
    }
}
