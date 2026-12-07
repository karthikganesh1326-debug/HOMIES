package com.homie.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

@Data
public class AccountDeletionRequest {
    @NotBlank
    @Pattern(regexp = "^[0-9]{6}$", message = "Enter the 6-digit verification code")
    private String otp;
}
