package com.homie.backend.service;

import com.homie.backend.dto.AuthResponse;
import com.homie.backend.dto.LoginRequest;
import com.homie.backend.entity.User;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service @RequiredArgsConstructor
public class AdminAuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    public AuthResponse login(LoginRequest request) {
        User user=users.findByEmailIgnoreCase(request.getEmail().trim()).orElseThrow(()->new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password"));
        if(user.getPassword()==null||!encoder.matches(request.getPassword(),user.getPassword())) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid email or password");
        if(!"ADMIN".equals(user.getRole())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Administrator access required");
        if("SUSPENDED".equals(user.getAccountStatus())) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"Administrator account is suspended");
        return new AuthResponse("Login successful",jwt.generateToken(user),user.getUsername(),user.getEmail());
    }
}
