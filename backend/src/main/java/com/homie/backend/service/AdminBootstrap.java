package com.homie.backend.service;

import com.homie.backend.entity.User;
import com.homie.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    @Value("${homie.admin.email:}") private String adminEmail;
    @Value("${homie.admin.initial-password:}") private String initialPassword;

    @Override @Transactional
    public void run(ApplicationArguments args) {
        User existing = users.findByEmailIgnoreCase(adminEmail.trim()).orElse(null);
        if (existing != null) {
            if (initialPassword != null && !initialPassword.isBlank()) {
                existing.setRole("ADMIN");
                users.save(existing);
            }
            return;
        }
        if (initialPassword == null || initialPassword.isBlank()) {
            System.out.println("HOMIE admin bootstrap skipped: configure HOMIE_ADMIN_INITIAL_PASSWORD or HOMIE_ADMIN_PASSWORD to initialize the administrator.");
            return;
        }
        if (initialPassword.length() < 12) throw new IllegalStateException("HOMIE_ADMIN_INITIAL_PASSWORD must contain at least 12 characters");
        String base = adminEmail.substring(0, adminEmail.indexOf('@')).toLowerCase().replaceAll("[^a-z0-9_]", "");
        String username = base.length() < 3 ? "homieadmin" : base;
        int suffix = 1;
        while (users.existsByUsernameIgnoreCase(username)) username = base + suffix++;
        User user = User.builder().email(adminEmail.trim().toLowerCase()).username(username)
                .password(encoder.encode(initialPassword)).profile("/assets/default1.jpeg").build();
        user.setRole("ADMIN");
        user.setAccountStatus("ACTIVE");
        users.save(user);
    }
}
