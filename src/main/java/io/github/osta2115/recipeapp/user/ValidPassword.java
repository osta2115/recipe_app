package io.github.osta2115.recipeapp.user;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Polityka hasła: liczy się długość, bez reguł składu (wielka litera, cyfra itp.) i bez ograniczania znaków – zgodnie z NIST SP 800-63B.
 * Górny limit w bajtach UTF-8 wynika z bcrypt, który bierze pod uwagę tylko pierwsze 72 bajty (dłuższe hasło Spring Security odrzuca wyjątkiem).
 * {@code null} uznawany za poprawny – obecność hasła sprawdza {@code @NotBlank}.
 */
@Documented
@Constraint(validatedBy = PasswordConstraintValidator.class)
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
@interface ValidPassword {

    String message() default "Invalid password";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
