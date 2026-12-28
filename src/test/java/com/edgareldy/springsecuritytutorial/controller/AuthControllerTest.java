package com.edgareldy.springsecuritytutorial.controller;

import com.edgareldy.springsecuritytutorial.dto.auth.ActivateAccountRequest;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.edgareldy.springsecuritytutorial.dto.auth.AuthResponse;
import com.edgareldy.springsecuritytutorial.dto.auth.ForgotPasswordRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.LoginRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.RegisterRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.ResetPasswordRequest;
import com.edgareldy.springsecuritytutorial.dto.user.UserResponse;
import com.edgareldy.springsecuritytutorial.service.AuthService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * MockMvc integration tests for {@link AuthController}, with
 * {@link AuthService} mocked. Servlet filters are disabled, so
 * {@code /me} and {@code /logout} rely on {@code @WithMockUser} rather
 * than a real JWT going through {@code JwtAuthFilter}. {@code JwtAuthFilter}
 * itself still needs to be instantiated though, since {@code @WebMvcTest}
 * auto-includes any {@code Filter} bean regardless of {@code addFilters};
 * its own collaborators ({@link JwtService}, {@link BlacklistedTokenService},
 * {@link UserDetailsServiceImpl}) are mocked purely so the context loads.
 * <p>
 * Created by edgar.muhamyangabo on 7/10/26
 * Author : edgar.muhamyangabo
 * Date : 7/10/26
 * Project : spring-security-tutorial
 */
@WebMvcTest(AuthController.class)
@AutoConfigureMockMvc(addFilters = false)
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuthService authService;

    @Test
    void _01_ShouldReturnCreatedUser_WhenRegistrationSucceeds() throws Exception {
        RegisterRequest request = new RegisterRequest("Jane", "Doe", "jane@example.com", "Str0ng-pass!", "Str0ng-pass!");
        UserResponse response = new UserResponse(1L, "Jane", "Doe", "jane@example.com", false, false, List.of());
        when(authService.register(any(RegisterRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.email").value("jane@example.com"));
    }

    @Test
    void _02_ShouldRejectRegistration_WhenPayloadIsInvalid() throws Exception {
        RegisterRequest request = new RegisterRequest("", "", "not-an-email", "short", "other");

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());

        verify(authService, never()).register(any());
    }

    @Test
    void _03_ShouldDelegateToService_WhenAccountIsActivated() throws Exception {
        mockMvc.perform(post("/api/v1/auth/activate-account")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ActivateAccountRequest("jane@example.com", "123456"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(authService).activateAccount("jane@example.com", "123456");
    }

    @Test
    void _04_ShouldReturnToken_WhenLoginSucceeds() throws Exception {
        LoginRequest request = new LoginRequest("jane@example.com", "password1");
        when(authService.login(any(LoginRequest.class))).thenReturn(new AuthResponse("jwt-token", "Bearer", "refresh-token", 3600));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.token").value("jwt-token"))
                .andExpect(jsonPath("$.data.refresh_token").value("refresh-token"));
    }

    @Test
    @WithMockUser(username = "jane@example.com")
    void _05_ShouldExtractBearerTokenAndDelegateToService_WhenLogoutIsCalled() throws Exception {
        mockMvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer jwt-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        verify(authService).logout("jwt-token");
    }

    @Test
    @WithMockUser(username = "jane@example.com")
    void _06_ShouldReturnCurrentUser_WhenMeIsQueried() throws Exception {
        UserResponse response = new UserResponse(1L, "Jane", "Doe", "jane@example.com", true, false, List.of());
        when(authService.me()).thenReturn(response);

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value("jane@example.com"));
    }

    @Test
    void _07_ShouldDelegateToService_WhenForgotPasswordIsRequested() throws Exception {
        ForgotPasswordRequest request = new ForgotPasswordRequest("jane@example.com");

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(authService).forgotPassword(eq("jane@example.com"));
    }

    @Test
    void _08_ShouldDelegateToService_WhenPasswordIsReset() throws Exception {
        ResetPasswordRequest request = new ResetPasswordRequest("reset-token", "N3w-password!", "N3w-password!");

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());

        verify(authService).resetPassword("reset-token", "N3w-password!");
    }
}
