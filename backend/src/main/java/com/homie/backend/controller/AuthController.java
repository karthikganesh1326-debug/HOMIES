
package com.homie.backend.controller;

import com.homie.backend.dto.RegisterRequest;
import com.homie.backend.dto.LoginRequest;
import com.homie.backend.dto.AuthResponse;
import com.homie.backend.service.AuthService;
import com.homie.backend.dto.OtpRequest;
import com.homie.backend.dto.PasswordResetRequest;
import com.homie.backend.dto.GoogleAuthRequest;
import com.homie.backend.dto.MessageResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor

public class AuthController {

    private final AuthService authService;

    @PostMapping("/register")
    public MessageResponse requestRegistrationOtp(@Valid @RequestBody RegisterRequest request) {
        return authService.requestRegistrationOtp(request);
    }

    @PostMapping("/register/verify-otp")
    public AuthResponse verifyRegistrationOtp(@Valid @RequestBody OtpRequest request) {
        return authService.verifyRegistrationOtp(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/google")
    public AuthResponse google(@Valid @RequestBody GoogleAuthRequest request) {
        return authService.authenticateGoogle(request.getIdToken());
    }

    @PostMapping("/password/forgot/request-otp")
    public MessageResponse requestPasswordReset(@Valid @RequestBody OtpRequest request) {
        return authService.requestPasswordReset(request.getEmail());
    }

    @PostMapping("/password/forgot/verify-otp")
    public MessageResponse verifyPasswordResetOtp(@Valid @RequestBody OtpRequest request) {
        return authService.verifyPasswordResetOtp(request);
    }

    @PostMapping("/password/forgot/reset")
    public MessageResponse resetPassword(@Valid @RequestBody PasswordResetRequest request) {
        return authService.resetPassword(request);
    }
}
