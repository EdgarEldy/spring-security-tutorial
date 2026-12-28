package com.edgareldy.springsecuritytutorial.validation.password;

import static org.assertj.core.api.Assertions.assertThat;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.Test;

/**
 * Tests {@link PasswordsMatchValidator} through a real Bean Validation engine.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
class PasswordsMatchValidatorTest {

    @Test
    void _01_ShouldReportNothing_WhenPasswordsMatch() {
        assertThat(violations(new Form("Str0ng-pass", "Str0ng-pass"))).isEmpty();
    }

    @Test
    void _02_ShouldReportTheConfirmationField_WhenPasswordsDiffer() {
        assertThat(violations(new Form("Str0ng-pass", "other"))).containsExactly("confirmPassword");
    }

    private java.util.List<String> violations(Form form) {
        try (ValidatorFactory factory = Validation.buildDefaultValidatorFactory()) {
            Validator validator = factory.getValidator();
            return validator.validate(form).stream().map(v -> v.getPropertyPath().toString()).toList();
        }
    }

    @PasswordsMatch
    record Form(String password, String confirmPassword) {
    }
}
