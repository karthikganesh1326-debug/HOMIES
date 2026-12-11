package com.homie.backend.service;

import com.homie.backend.dto.AuthResponse;
import com.homie.backend.dto.LoginRequest;
import com.homie.backend.entity.User;
import com.homie.backend.repository.AuthOtpRepository;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthServiceGoogleJwtTests {
    private UserRepository userRepository;
    private PasswordEncoder passwordEncoder;
    private GoogleIdentityService googleIdentityService;
    private JwtService jwtService;
    private AuthService authService;

    @BeforeEach
    void setUp() {
        userRepository = mock(UserRepository.class);
        AuthOtpRepository otpRepository = mock(AuthOtpRepository.class);
        passwordEncoder = mock(PasswordEncoder.class);
        AuthEmailService emailService = mock(AuthEmailService.class);
        googleIdentityService = mock(GoogleIdentityService.class);
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", "homie-test-only-signing-key-at-least-32-bytes");
        ReflectionTestUtils.setField(jwtService, "expiration", 3_600_000L);
        authService = new AuthService(userRepository, otpRepository, passwordEncoder, jwtService,
                emailService, googleIdentityService);
    }

    @Test
    void googleLoginReturnsSignedJwtForPersistedNormalizedUser() {
        String email = "person@example.test";
        when(googleIdentityService.verify("test-id-token"))
                .thenReturn(new GoogleIdentityService.GoogleIdentity("google-subject", email, "Test Person"));
        when(userRepository.findByGoogleSubject("google-subject")).thenReturn(Optional.empty());
        when(userRepository.findByEmailIgnoreCase(email)).thenReturn(Optional.empty());
        when(userRepository.existsByUsernameIgnoreCase(anyString())).thenReturn(false);
        when(userRepository.saveAndFlush(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = authService.authenticateGoogle("test-id-token");

        assertEquals(email, response.getEmail());
        assertEquals(email, jwtService.extractEmail(response.getToken()));
        assertEquals(0, jwtService.extractTokenVersion(response.getToken()));
        verify(userRepository).saveAndFlush(argThat(user -> email.equals(user.getEmail())));
    }

    @Test
    void emailPasswordLoginUsesSameSignedJwtSubjectAndTokenVersion() {
        User user = User.builder()
                .id(14L)
                .username("testperson")
                .email("person@example.test")
                .password("encoded-password")
                .tokenVersion(3)
                .accountStatus("ACTIVE")
                .build();
        when(userRepository.findByEmailIgnoreCase("person@example.test")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("correct-password", "encoded-password")).thenReturn(true);
        LoginRequest request = new LoginRequest();
        request.setEmail("PERSON@example.test");
        request.setPassword("correct-password");

        AuthResponse response = authService.login(request);

        assertEquals(user.getEmail(), jwtService.extractEmail(response.getToken()));
        assertEquals(3, jwtService.extractTokenVersion(response.getToken()));
    }
}
