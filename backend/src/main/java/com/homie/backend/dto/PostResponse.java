package com.homie.backend.dto;

import java.time.Instant;

public record PostResponse(
        Long id,
        UserSummary user,
        String image,
        String caption,
        long likes,
        boolean liked,
        long comments,
        boolean saved,
        Instant createdAt
) {
    public record UserSummary(Long id, String username, String profile) {}
}
