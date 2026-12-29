package com.edgareldy.springsecuritytutorial.validation.password;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Objects;
import org.springframework.beans.DirectFieldAccessor;

/**
 * Checks the two fields named by {@link PasswordsMatch} and reports the error on
 * the confirmation field.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
public class PasswordsMatchValidator implements ConstraintValidator<PasswordsMatch, Object> {

    private String passwordField;
    private String confirmPasswordField;

    @Override
    public void initialize(PasswordsMatch annotation) {
        this.passwordField = annotation.passwordField();
        this.confirmPasswordField = annotation.confirmPasswordField();
    }

    @Override
    public boolean isValid(Object value, ConstraintValidatorContext context) {
        // Records have no JavaBean getters: read the fields directly.
        DirectFieldAccessor accessor = new DirectFieldAccessor(value);
        if (Objects.equals(accessor.getPropertyValue(passwordField),
                accessor.getPropertyValue(confirmPasswordField))) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                .addPropertyNode(confirmPasswordField)
                .addConstraintViolation();
        return false;
    }
}
