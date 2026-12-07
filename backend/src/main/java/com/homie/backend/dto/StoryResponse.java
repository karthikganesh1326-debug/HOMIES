package com.homie.backend.dto;
import java.time.Instant;
public record StoryResponse(Long id, PostResponse.UserSummary user, String image, Instant createdAt) {}
