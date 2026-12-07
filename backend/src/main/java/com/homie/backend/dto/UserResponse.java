
package com.homie.backend.dto;

public record UserResponse(
        Long id,
        String username,
        String email,
        String name,
        String bio,
        String profile,
        boolean privateAccount,
        boolean verified
) {
}
