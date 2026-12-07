package com.homie.backend;

import com.homie.backend.dto.*;
import com.homie.backend.entity.AuthOtp;
import com.homie.backend.entity.User;
import com.homie.backend.repository.AuthOtpRepository;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.security.JwtService;
import com.homie.backend.service.AuthEmailService;
import com.homie.backend.service.AuthService;
import com.homie.backend.service.GoogleIdentityService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "homie.support.email=support-test@example.test")
@AutoConfigureMockMvc
@Transactional
class AuthOtpFlowTests {
    @Autowired private MockMvc mvc;
    @Autowired private AuthService authService;
    @Autowired private UserRepository userRepository;
    @Autowired private AuthOtpRepository otpRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;
    @MockitoBean private AuthEmailService emailService;
    @MockitoBean private GoogleIdentityService googleIdentityService;

    @Test
    void registrationCreatesAccountOnlyAfterCorrectOtpAndKeepsBlueTickSeparate() {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String email = "register-" + suffix + "@example.test";
        String username = "reg_" + suffix;
        AtomicReference<String> sentCode = new AtomicReference<>();
        doAnswer(invocation -> { sentCode.set(invocation.getArgument(1)); return null; })
                .when(emailService).sendRegistrationCode(anyString(), anyString());

        RegisterRequest request = new RegisterRequest();
        request.setEmail(email);
        request.setUsername(username);
        request.setPassword("TestPassword123");
        authService.requestRegistrationOtp(request);

        assertFalse(userRepository.existsByEmailIgnoreCase(email));
        AuthOtp storedOtp = otpRepository.findByEmailAndPurpose(email, AuthOtp.Purpose.REGISTRATION).orElseThrow();
        assertNotEquals(sentCode.get(), storedOtp.getSecretHash());
        assertTrue(passwordEncoder.matches(sentCode.get(), storedOtp.getSecretHash()));
        assertThrows(ResponseStatusException.class, () -> authService.verifyRegistrationOtp(
                otp(email, "999999".equals(sentCode.get()) ? "999998" : "999999")));

        AuthResponse response = authService.verifyRegistrationOtp(otp(email, sentCode.get()));
        User user = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertEquals(username, response.getUsername());
        assertTrue(user.isEmailVerified());
        assertEquals("ACTIVE", user.getAccountStatus(), "New registrations must start active");
        assertFalse(user.isVerified(), "Email verification must not grant the paid blue tick");
        assertTrue(java.util.Set.of("/assets/default1.jpeg", "/assets/default2.jpeg", "/assets/default3.jpeg")
                .contains(user.getProfile()));
        assertTrue(passwordEncoder.matches("TestPassword123", user.getPassword()));
        assertTrue(otpRepository.findByEmailAndPurpose(email, AuthOtp.Purpose.REGISTRATION).orElseThrow().isConsumed());
        assertEquals(username, authService.login(login(email, "TestPassword123")).getUsername());
    }

    @Test
    void newGoogleAccountGetsOnePersistedDefaultProfilePicture() {
        String email = "google-" + UUID.randomUUID() + "@example.test";
        when(googleIdentityService.verify("verified-test-id-token"))
                .thenReturn(new GoogleIdentityService.GoogleIdentity("google-subject-" + UUID.randomUUID(), email, "Homie User"));

        AuthResponse response = authService.authenticateGoogle("verified-test-id-token");
        User created = userRepository.findByEmailIgnoreCase(email).orElseThrow();

        assertTrue(java.util.Set.of("/assets/default1.jpeg", "/assets/default2.jpeg", "/assets/default3.jpeg")
                .contains(created.getProfile()));
        authService.authenticateGoogle("verified-test-id-token");
        assertEquals(created.getProfile(), userRepository.findByEmailIgnoreCase(email).orElseThrow().getProfile());
        assertEquals(email, response.getEmail());
    }

    @Test
    void resetOtpCreatesSingleUseAuthorizationAndInvalidatesExistingJwtVersion() {
        String email = "reset-" + UUID.randomUUID() + "@example.test";
        User user = userRepository.saveAndFlush(User.builder().username("reset_" + UUID.randomUUID().toString().substring(0, 8))
                .email(email).password(passwordEncoder.encode("OldPassword123")).build());
        String oldJwt = jwtService.generateToken(user);
        AtomicReference<String> sentCode = new AtomicReference<>();
        doAnswer(invocation -> { sentCode.set(invocation.getArgument(1)); return null; })
                .when(emailService).sendPasswordResetCode(anyString(), anyString());

        authService.requestPasswordReset(email);
        assertNotNull(sentCode.get());
        MessageResponse verified = authService.verifyPasswordResetOtp(otp(email, sentCode.get()));
        assertNotNull(verified.getResetToken());
        PasswordResetRequest reset = new PasswordResetRequest();
        reset.setEmail(email);
        reset.setResetToken(verified.getResetToken());
        reset.setPassword("NewPassword123");
        authService.resetPassword(reset);

        User updated = userRepository.findByEmailIgnoreCase(email).orElseThrow();
        assertTrue(passwordEncoder.matches("NewPassword123", updated.getPassword()));
        assertEquals(1, updated.getTokenVersion());
        assertEquals(0, jwtService.extractTokenVersion(oldJwt));
        assertThrows(ResponseStatusException.class, () -> authService.resetPassword(reset));
        assertEquals("Login successful", authService.login(login(email, "NewPassword123")).getMessage());
    }

    @Test
    void unknownResetEmailReturnsSameGenericMessageWithoutSendingMail() {
        String email = "unknown-" + UUID.randomUUID() + "@example.test";
        MessageResponse response = authService.requestPasswordReset(email);
        assertEquals("If an account exists for this email, a verification code has been sent.", response.getMessage());
        assertNotNull(otpRepository.findByEmailAndPurpose(email, AuthOtp.Purpose.PASSWORD_RESET).orElse(null));
        verify(emailService, never()).sendPasswordResetCode(anyString(), anyString());
    }

    @Test
    void suspendedLoginReturnsExplicitCodeAndConfiguredSupportContact() throws Exception {
        String email = "suspended-" + UUID.randomUUID() + "@example.test";
        userRepository.saveAndFlush(User.builder().username("suspended_" + UUID.randomUUID().toString().substring(0, 8))
                .email(email).password(passwordEncoder.encode("TestPassword123"))
                .accountStatus("SUSPENDED").suspensionReason("Policy review").build());

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"TestPassword123\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCOUNT_SUSPENDED"))
                .andExpect(jsonPath("$.supportEmail").value("support-test@example.test"));

        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"wrong-password\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").doesNotExist());
    }

    private OtpRequest otp(String email, String code) {
        OtpRequest request = new OtpRequest();
        request.setEmail(email);
        request.setOtp(code);
        return request;
    }

    private LoginRequest login(String email, String password) {
        LoginRequest request = new LoginRequest();
        request.setEmail(email);
        request.setPassword(password);
        return request;
    }
}
