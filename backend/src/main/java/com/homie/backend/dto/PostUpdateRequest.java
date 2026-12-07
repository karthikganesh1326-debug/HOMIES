package com.homie.backend.dto;

import jakarta.validation.constraints.Size;

public record PostUpdateRequest(
        @Size(max = 16_000_000) String image,
        @Size(max = 16_000_000) String originalImage,
        @Size(max = 2200) String caption
) {}
