package io.github.osta2115.recipeapp.common;

import lombok.Getter;

import static io.github.osta2115.recipeapp.common.ErrorType.BAD_REQUEST;
import static io.github.osta2115.recipeapp.common.ErrorType.CONFLICT;
import static io.github.osta2115.recipeapp.common.ErrorType.FORBIDDEN;
import static io.github.osta2115.recipeapp.common.ErrorType.INTERNAL;
import static io.github.osta2115.recipeapp.common.ErrorType.UNAUTHORIZED;

@Getter
public enum ErrorCode {
    USERNAME_TAKEN(CONFLICT, "User with username already exists"),
    EMAIL_TAKEN(CONFLICT, "User with email already exists"),
    VALIDATION_FAILED(BAD_REQUEST, "Request validation failed"),
    INTERNAL_ERROR(INTERNAL, "Unexpected error"),
    INVALID_CREDENTIALS(UNAUTHORIZED, "Bad credentials"),
    AUTHENTICATION_REQUIRED(UNAUTHORIZED, "Authentication required"),
    ACCESS_DENIED(FORBIDDEN, "Access denied"),
    INVALID_CSRF_TOKEN(FORBIDDEN, "Invalid or missing CSRF token");

    private final ErrorType errorType;
    private final String message;

    ErrorCode(ErrorType errorType, String message) {
        this.errorType = errorType;
        this.message = message;
    }
}
