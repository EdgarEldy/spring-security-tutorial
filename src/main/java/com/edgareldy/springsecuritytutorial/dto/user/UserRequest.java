package com.edgareldy.springsecuritytutorial.dto.user;

import com.edgareldy.springsecuritytutorial.validation.password.ValidPassword;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload used internally by {@code UserService.createUser} to create a
 * disabled account. No controller maps to it directly in feature/users:
 * feature/auth's {@code AuthServiceImpl.register} is the first real caller,
 * building this record from its own {@code RegisterRequest}.
 * <p>
 * Created by edgar.muhamyangabo on 7/9/26
 * Author : edgar.muhamyangabo
 * Date : 7/9/26
 * Project : spring-security-tutorial
 */
public record UserRequest(

        @JsonProperty("first_name")
        @NotBlank(message = "First name must not be blank")
        @Size(max = 50, message = "First name must be at most 50 characters long")
        String firstName,

        @JsonProperty("last_name")
        @NotBlank(message = "Last name must not be blank")
        @Size(max = 100, message = "Last name must be at most 100 characters long")
        String lastName,

        @NotBlank(message = "Email must not be blank")
        @Email(message = "Email must be a valid email address")
        @Size(max = 100, message = "Email must be at most 100 characters long")
        String email,

        @NotBlank(message = "Password must not be blank")
        @ValidPassword
        String password
) {
}
