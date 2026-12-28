package com.edgareldy.springsecuritytutorial.validation.password;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.nio.charset.StandardCharsets;
import java.util.regex.Pattern;

/**
 * Checks the policy behind {@link ValidPassword}. The upper bound is in bytes
 * because BCrypt cannot hash more than 72 of them.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public class PasswordValidator implements ConstraintValidator<ValidPassword, String> {

    private static final int MAX_BYTES = 72;
    private static final Pattern PATTERN = Pattern.compile("^(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9])\\S{8,}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // A missing value is reported by @NotBlank.
        if (value == null) {
            return true;
        }
        return PATTERN.matcher(value).matches() && value.getBytes(StandardCharsets.UTF_8).length <= MAX_BYTES;
    }
}
