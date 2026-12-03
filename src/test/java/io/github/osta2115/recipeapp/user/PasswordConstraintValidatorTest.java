package io.github.osta2115.recipeapp.user;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Walidacja pola {@code password} w {@link UserRegistrationRequest} – razem z {@code @NotBlank}, tak jak w żądaniu HTTP.
 */
class PasswordConstraintValidatorTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void shouldAcceptPasswordWithMinimumLength() {
        assertThat(validate("a".repeat(12))).isEmpty();
    }

    @Test
    void shouldRejectTooShortPassword() {
        assertThat(messages(validate("a".repeat(11)))).containsExactly("password must be at least 12 characters long");
    }

    @Test
    void shouldAcceptPassphraseWithSpacesAndPolishLetters() {
        assertThat(validate("zielona żaba je obiad")).isEmpty();
    }

    @Test
    void shouldCountCharactersNotUtf16Units() {
        // 6 emoji = 12 jednostek UTF-16, ale tylko 6 znaków
        assertThat(messages(validate("💩".repeat(6)))).containsExactly("password must be at least 12 characters long");
    }

    @Test
    void shouldAcceptPasswordOfExactly72Bytes() {
        assertThat(validate("a".repeat(72))).isEmpty();
    }

    @Test
    void shouldRejectPasswordLongerThan72Bytes() {
        assertThat(messages(validate("a".repeat(73)))).containsExactly("password is too long (max 72 bytes)");
    }

    @Test
    void shouldMeasureUpperLimitInBytesNotCharacters() {
        // 37 znaków, ale „ż” to 2 bajty w UTF-8 → 74 bajty
        assertThat(messages(validate("ż".repeat(37)))).containsExactly("password is too long (max 72 bytes)");
    }

    @Test
    void shouldReportOnlyNotBlankForMissingPassword() {
        Set<ConstraintViolation<UserRegistrationRequest>> violations = validate(null);

        assertThat(violations).singleElement()
                              .extracting(violation -> violation.getConstraintDescriptor()
                                                                .getAnnotation()
                                                                .annotationType())
                              .isEqualTo(NotBlank.class);
    }

    private static Set<ConstraintViolation<UserRegistrationRequest>> validate(String password) {
        return validator.validateValue(UserRegistrationRequest.class, "password", password);
    }

    private static Set<String> messages(Set<ConstraintViolation<UserRegistrationRequest>> violations) {
        return violations.stream()
                         .map(ConstraintViolation::getMessage)
                         .collect(java.util.stream.Collectors.toSet());
    }
}
