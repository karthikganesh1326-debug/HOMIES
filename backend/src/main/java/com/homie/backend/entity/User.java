package com.homie.backend.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Builder.Default
    @Column(name = "created_at", nullable = false, updatable = false, columnDefinition = "datetime(6) not null default current_timestamp(6)")
    private java.time.Instant createdAt = java.time.Instant.now();

    @Column(nullable = false, unique = true)
    private String username;

    private String name;

    private String bio;

    @Column(columnDefinition = "MEDIUMTEXT")
    private String profile;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Builder.Default
    @Column(nullable = false, length = 16, columnDefinition = "varchar(16) not null default 'ACTIVE'")
    private String role = "USER";

    @Builder.Default
    @Column(nullable = false, length = 16)
    private String accountStatus = "ACTIVE";

    @Column(length = 1000)
    private String suspensionReason;

    private java.time.Instant suspendedAt;

    private Long suspendedByAdminId;

    @Column(length = 255)
    private String suspendedByAdminEmail;

    @Column(name = "google_subject", unique = true, length = 255)
    private String googleSubject;

    @Builder.Default
    @Column(name = "token_version", nullable = false)
    private int tokenVersion = 0;

    @Builder.Default
    @Column(name = "is_private", nullable = false, columnDefinition = "boolean not null default false")
    private boolean privateAccount = false;

    @Builder.Default
    @Column(name = "is_verified", nullable = false, columnDefinition = "boolean not null default false")
    private boolean verified = false;

    @Column(name = "verified_at")
    private java.time.Instant verifiedAt;

    @Builder.Default
    @Column(name = "email_verified", nullable = false, columnDefinition = "boolean not null default false")
    private boolean emailVerified = false;

    @Column(name = "email_verified_at")
    private java.time.Instant emailVerifiedAt;
}
