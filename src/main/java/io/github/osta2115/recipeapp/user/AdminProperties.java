package io.github.osta2115.recipeapp.user;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.admin")
record AdminProperties(String email, String password, String username) {

    boolean isNotConfigured() {
        return isBlank(email) && isBlank(password) && isBlank(username);
    }

    UserRegistrationRequest toRegistrationRequest() {
        return new UserRegistrationRequest(username, email, password);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    @Override
    public String toString() {
        return "AdminProperties{" +
               "username='" + username + '\'' +
               ", email='" + email + '\'' +
               '}';
    }
}
