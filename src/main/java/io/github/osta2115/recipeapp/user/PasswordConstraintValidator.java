package io.github.osta2115.recipeapp.user;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import static java.nio.charset.StandardCharsets.UTF_8;

public class PasswordConstraintValidator implements ConstraintValidator<ValidPassword, String> {

    static final int MIN_LENGTH = 12;
    static final int MAX_BYTES = 72;

    @Override
    public boolean isValid(String password, ConstraintValidatorContext context) {
        if (password == null) {
            return true;
        }

        // Długość w znakach (code pointach), nie w jednostkach UTF-16 – emoji to jeden znak, nie dwa.
        if (password.codePointCount(0, password.length()) < MIN_LENGTH) {
            return violation(context, "password must be at least " + MIN_LENGTH + " characters long");
        }

        if (password.getBytes(UTF_8).length > MAX_BYTES) {
            return violation(context, "password is too long (max " + MAX_BYTES + " bytes)");
        }

        return true;
    }

    private static boolean violation(ConstraintValidatorContext context, String message) {
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(message)
               .addConstraintViolation();
        return false;
    }
}
