package com.homie.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "admin_activity_logs")
@Getter @Setter @NoArgsConstructor
public class AdminActivityLog {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private Long adminId;
    @Column(nullable = false) private String adminEmail;
    @Column(nullable = false, length = 48) private String actionType;
    @Column(nullable = false, length = 32) private String targetType;
    private Long targetId;
    private String targetLabel;
    @Column(length = 1000) private String reason;
    @Column(nullable = false) private Instant createdAt = Instant.now();
}
