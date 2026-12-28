package com.edgareldy.springsecuritytutorial.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.edgareldy.springsecuritytutorial.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * HTTP contract of {@link PasswordResetController}.
 * <p>
 * Created by edgar.muhamyangabo on 12/28/26
 * Author : edgar.muhamyangabo
 * Date : 12/28/26
 * Project : spring-security-tutorial
 */
@WebMvcTest(PasswordResetController.class)
@AutoConfigureMockMvc(addFilters = false)
class PasswordResetControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @Test
    void _01_ShouldSendACode_WhenAnEmailIsGiven() throws Exception {
        send("/mobile", "{\"email\":\"ada@example.com\"}", 200);

        verify(authService).forgotPasswordWithOtp("ada@example.com");
    }

    @Test
    void _02_ShouldCheckTheCode_WhenVerifying() throws Exception {
        send("/verify-otp", "{\"email\":\"ada@example.com\",\"otp\":\"123456\"}", 200);

        verify(authService).verifyResetOtp("ada@example.com", "123456");
    }

    @Test
    void _03_ShouldReturn400_WhenTheConfirmationDiffers() throws Exception {
        send("/confirm-otp", "{\"email\":\"ada@example.com\",\"otp\":\"123456\","
                + "\"new_password\":\"N3w-password!\",\"confirm_password\":\"other\"}", 400);

        verifyNoInteractions(authService);
    }

    private void send(String path, String body, int expected) throws Exception {
        mockMvc.perform(post("/api/v1/password-reset" + path)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().is(expected));
    }
}
