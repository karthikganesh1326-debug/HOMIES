package com.homie.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;

@Entity
@Table(name = "reels")
@Getter @Setter @NoArgsConstructor
public class Reel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String video;
    @Column(length = 2200)
    private String caption;
    @Column(nullable = false)
    private long views = 0;
    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
