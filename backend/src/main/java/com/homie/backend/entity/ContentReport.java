package com.homie.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "content_reports", uniqueConstraints = @UniqueConstraint(columnNames = {"reporter_id", "target_type", "target_id"}))
@Getter @Setter @NoArgsConstructor
public class ContentReport {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private Long reporterId;
    @Column(nullable = false) private String reporterEmail;
    @Column(nullable = false, length = 16) private String targetType;
    @Column(nullable = false) private Long targetId;
    private Long targetOwnerId;
    @Column(nullable = false, length = 32) private String reason;
    @Column(length = 1000) private String details;
    @Column(nullable = false, length = 16) private String status = "PENDING";
    @Column(length = 1000) private String decision;
    private Long reviewedByAdminId;
    private String reviewedByAdminEmail;
    @Column(nullable = false) private Instant createdAt = Instant.now();
    private Instant reviewedAt;
}
