package com.homie.backend.controller;
import com.homie.backend.dto.AuthResponse;
import com.homie.backend.dto.LoginRequest;
import com.homie.backend.service.AdminAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/auth") @RequiredArgsConstructor
public class AdminAuthController {
    private final AdminAuthService auth;
    @PostMapping("/login") public AuthResponse login(@Valid @RequestBody LoginRequest request) { return auth.login(request); }
}
