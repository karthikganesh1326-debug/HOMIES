package com.homie.backend.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.Instant;

@Entity
@Table(name = "auth_otps", uniqueConstraints = @UniqueConstraint(name = "uk_auth_otp_email_purpose", columnNames = {"email", "purpose"}))
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuthOtp {
    public enum Purpose { REGISTRATION, PASSWORD_RESET, RESET_AUTHORIZATION, ACCOUNT_DELETION }

    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 254)
    private String email;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 32, columnDefinition = "varchar(32)")
    private Purpose purpose;
    @Column(name = "secret_hash", nullable = false, length = 100)
    private String secretHash;
    @Column(name = "pending_username", length = 30)
    private String pendingUsername;
    @Column(name = "pending_password_hash", length = 100)
    private String pendingPasswordHash;
    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;
    @Column(name = "window_started_at", nullable = false)
    private Instant windowStartedAt;
    @Column(name = "window_issue_count", nullable = false)
    private int windowIssueCount;
    @Column(nullable = false)
    private int attempts;
    @Column(nullable = false)
    private boolean consumed;
}
