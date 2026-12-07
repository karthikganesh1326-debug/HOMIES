
package com.homie.backend.dto;

import jakarta.validation.constraints.Size;

public record UserProfileRequest(
        @Size(max = 30) String username,
        @Size(max = 100) String name,
        @Size(max = 500) String bio,
        @Size(max = 5_000_000) String profile
) {}
