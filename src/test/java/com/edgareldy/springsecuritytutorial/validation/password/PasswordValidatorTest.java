package com.edgareldy.springsecuritytutorial.validation.password;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link PasswordValidator}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
class PasswordValidatorTest {

    private final PasswordValidator validator = new PasswordValidator();

    @Test
    void _01_ShouldAccept_WhenPasswordFollowsThePolicy() {
        assertThat(validator.isValid("Str0ng-pass", null)).isTrue();
    }

    @Test
    void _02_ShouldAccept_WhenValueIsNull() {
        assertThat(validator.isValid(null, null)).isTrue();
    }

    @Test
    void _03_ShouldReject_WhenACharacterClassIsMissing() {
        assertThat(validator.isValid("str0ng-pass", null)).isFalse();
        assertThat(validator.isValid("Strong-pass", null)).isFalse();
        assertThat(validator.isValid("Str0ngpass", null)).isFalse();
    }

    @Test
    void _04_ShouldReject_WhenPasswordIsTooShortOrHasSpaces() {
        assertThat(validator.isValid("St0-a", null)).isFalse();
        assertThat(validator.isValid("Str0ng pass-", null)).isFalse();
    }

    @Test
    void _05_ShouldReject_WhenPasswordExceedsTheBcryptLimit() {
        assertThat(validator.isValid("Aa1-" + "a".repeat(69), null)).isFalse();
    }
}
