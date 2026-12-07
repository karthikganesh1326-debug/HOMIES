package com.homie.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "posts")
@Getter
@Setter
@NoArgsConstructor
public class Post {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, columnDefinition = "MEDIUMTEXT")
    private String image;

    @Column(name = "original_image", columnDefinition = "MEDIUMTEXT")
    private String originalImage;

    @Column(length = 2200)
    private String caption;

    @Column(nullable = false, updatable = false)
    private Instant createdAt = Instant.now();
}
