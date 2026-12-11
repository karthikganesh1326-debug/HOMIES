package com.homie.backend.dto;

import java.util.List;

public record PostFeedResponse(List<PostResponse> content, int page, int size, boolean hasMore) {}
