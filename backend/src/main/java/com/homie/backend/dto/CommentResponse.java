package com.homie.backend.dto;

import java.time.Instant;

public record CommentResponse(Long id, Long postId, PostResponse.UserSummary user, String content, Instant createdAt) {}
