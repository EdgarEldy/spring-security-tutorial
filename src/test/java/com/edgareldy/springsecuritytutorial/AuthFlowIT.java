package com.edgareldy.springsecuritytutorial;

import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.context.TestPropertySource;
import com.fasterxml.jackson.databind.JsonNode;
import com.edgareldy.springsecuritytutorial.dto.auth.ResetPasswordOtpRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.ResendActivationRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.RefreshTokenRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.ActivateAccountRequest;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.edgareldy.springsecuritytutorial.dto.auth.ForgotPasswordRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.LoginRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.RegisterRequest;
import com.edgareldy.springsecuritytutorial.dto.auth.ResetPasswordRequest;
import com.edgareldy.springsecuritytutorial.entity.ActivationToken;
import com.edgareldy.springsecuritytutorial.entity.PasswordResetToken;
import com.edgareldy.springsecuritytutorial.entity.User;
import com.edgareldy.springsecuritytutorial.repository.ActivationTokenRepository;
import com.edgareldy.springsecuritytutorial.repository.PasswordResetTokenRepository;
import com.edgareldy.springsecuritytutorial.repository.UserRepository;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

/**
 * End-to-end integration test for the full authentication flow, exercised
 * through real HTTP calls against the actual {@code SecurityFilterChain}
 * (filters are not disabled here, unlike the {@code @WebMvcTest} slices),
 * a real Postgres instance via Testcontainers, and real JWTs. Covers both
 * the happy path (register, activate, login, access a protected endpoint,
 * logout, then rejection) and the error cases the README calls out
 * explicitly: unactivated account, locked account, expired/already-used
 * token, and wrong credentials.
 * <p>
 * Created by edgar.muhamyangabo on 7/10/26
 * Author : edgar.muhamyangabo
 * Date : 7/10/26
 * Project : spring-security-tutorial
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@TestPropertySource(properties = {"app.rate-limit.enabled=false", "app.mail.retry.max-attempts=1"})
class AuthFlowIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ActivationTokenRepository activationTokenRepository;

    @Autowired
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Test
    void _01_ShouldRejectRequestAfterLogout_WhenFullRegisterActivateLoginFlowIsFollowed() throws Exception {
        String email = "flow@example.com";
        register(email, "Str0ng-pass!");
        String activationToken = findActivationToken(email);

        mockMvc.perform(activation(email, activationToken))
                .andExpect(status().isOk());

        String jwt = login(email, "Str0ng-pass!");

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(email));

        mockMvc.perform(post("/api/v1/auth/logout").header("Authorization", "Bearer " + jwt))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + jwt))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _02_ShouldRejectLogin_WhenAccountIsNotActivated() throws Exception {
        String email = "unactivated@example.com";
        register(email, "Str0ng-pass!");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, "Str0ng-pass!"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _03_ShouldRejectLogin_WhenAccountIsLocked() throws Exception {
        String email = "locked@example.com";
        register(email, "Str0ng-pass!");
        mockMvc.perform(activation(email, findActivationToken(email)))
                .andExpect(status().isOk());

        User user = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        user.setAccountLocked(true);
        userRepository.save(user);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, "Str0ng-pass!"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _04_ShouldRejectLogin_WhenPasswordIsWrong() throws Exception {
        String email = "wrongpass@example.com";
        register(email, "Str0ng-pass!");
        mockMvc.perform(activation(email, findActivationToken(email)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, "Wr0ng-pass!"))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void _05_ShouldRejectActivation_WhenTokenIsExpired() throws Exception {
        String email = "expiredtoken@example.com";
        register(email, "Str0ng-pass!");
        ActivationToken activationToken = findActivationTokenEntity(email);
        activationToken.setExpiresAt(Instant.now().minusSeconds(60));
        activationTokenRepository.save(activationToken);

        mockMvc.perform(activation(email, activationToken.getToken()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void _06_ShouldRejectActivation_WhenTokenIsAlreadyUsed() throws Exception {
        String email = "reusedtoken@example.com";
        register(email, "Str0ng-pass!");
        String token = findActivationToken(email);

        mockMvc.perform(activation(email, token))
                .andExpect(status().isOk());
        mockMvc.perform(activation(email, token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void _07_ShouldAllowLoginWithNewPasswordAndRejectReuse_WhenPasswordIsReset() throws Exception {
        String email = "reset@example.com";
        register(email, "Str0ng-pass!");
        mockMvc.perform(activation(email, findActivationToken(email)))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/auth/forgot-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ForgotPasswordRequest(email))))
                .andExpect(status().isOk());
        String resetToken = findPasswordResetToken(email);

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest(resetToken, "N3w-password!", "N3w-password!"))))
                .andExpect(status().isOk());

        login(email, "N3w-password!");

        mockMvc.perform(post("/api/v1/auth/reset-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ResetPasswordRequest(resetToken, "An0ther-password!", "An0ther-password!"))))
                .andExpect(status().isBadRequest());
    }

    @Test
    void _08_ShouldRevokeEveryToken_WhenThePasswordIsReset() throws Exception {
        String email = "revoke@example.com";
        activate(email);
        JsonNode session = session(email, "Str0ng-pass!");

        postJson("/api/v1/password-reset/mobile", new ForgotPasswordRequest(email)).andExpect(status().isOk());
        postJson("/api/v1/password-reset/confirm-otp",
                new ResetPasswordOtpRequest(email, findPasswordResetToken(email), "N3w-password!", "N3w-password!"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + session.path("token").asText()))
                .andExpect(status().isUnauthorized());
        postJson("/api/v1/auth/refresh-token", new RefreshTokenRequest(session.path("refresh_token").asText()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void _09_ShouldAcceptARefreshTokenOnlyOnce_WhenItIsRotated() throws Exception {
        String email = "rotate@example.com";
        activate(email);
        RefreshTokenRequest first = new RefreshTokenRequest(session(email, "Str0ng-pass!").path("refresh_token").asText());

        postJson("/api/v1/auth/refresh-token", first).andExpect(status().isOk());

        postJson("/api/v1/auth/refresh-token", first).andExpect(status().isBadRequest());
    }

    @Test
    void _10_ShouldAnswerAlike_WhenTheEmailIsUnknown() throws Exception {
        postJson("/api/v1/auth/forgot-password", new ForgotPasswordRequest("nobody@example.com"))
                .andExpect(status().isOk());
        postJson("/api/v1/password-reset/mobile", new ForgotPasswordRequest("nobody@example.com"))
                .andExpect(status().isOk());
        postJson("/api/v1/auth/resend-activation", new ResendActivationRequest("nobody@example.com"))
                .andExpect(status().isOk());
    }

    @Test
    void _11_ShouldForbidActuator_WhenTheUserIsNotAnAdmin() throws Exception {
        String email = "plain@example.com";
        activate(email);

        mockMvc.perform(get("/actuator/metrics")
                        .header("Authorization", "Bearer " + login(email, "Str0ng-pass!")))
                .andExpect(status().isForbidden());
    }

    @Test
    void _12_ShouldNotRevealTheAccountState_WhenThePasswordIsWrong() throws Exception {
        String email = "hidden@example.com";
        register(email, "Str0ng-pass!");

        postJson("/api/v1/auth/login", new LoginRequest(email, "Wr0ng-pass!"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid email or password"));
    }

    private void activate(String email) throws Exception {
        register(email, "Str0ng-pass!");
        mockMvc.perform(activation(email, findActivationToken(email))).andExpect(status().isOk());
    }

    private JsonNode session(String email, String password) throws Exception {
        String body = postJson("/api/v1/auth/login", new LoginRequest(email, password))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(body).path("data");
    }

    private ResultActions postJson(String path, Object body) throws Exception {
        return mockMvc.perform(post(path)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(body)));
    }

    private MockHttpServletRequestBuilder activation(String email, String otp) throws Exception {
        return post("/api/v1/auth/activate-account")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new ActivateAccountRequest(email, otp)));
    }

    private void register(String email, String password) throws Exception {
        RegisterRequest request = new RegisterRequest("Jane", "Doe", email, password, password);
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }

    private String login(String email, String password) throws Exception {
        String body = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest(email, password))))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        return objectMapper.readTree(body).path("data").path("token").asText();
    }

    private String findActivationToken(String email) {
        return findActivationTokenEntity(email).getToken();
    }

    private ActivationToken findActivationTokenEntity(String email) {
        Long userId = userRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
        return activationTokenRepository.findAll().stream()
                .filter(token -> token.getUser().getId().equals(userId))
                .findFirst()
                .orElseThrow();
    }

    private String findPasswordResetToken(String email) {
        Long userId = userRepository.findByEmailIgnoreCase(email).orElseThrow().getId();
        return passwordResetTokenRepository.findAll().stream()
                .filter(token -> token.getUser().getId().equals(userId))
                .map(PasswordResetToken::getToken)
                .findFirst()
                .orElseThrow();
    }
}
