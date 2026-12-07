package com.homie.backend.dto;
import java.time.Instant;
public record ReelResponse(Long id, PostResponse.UserSummary user, String video, String caption, long likes, boolean liked, long comments, long views, Instant createdAt) {}
