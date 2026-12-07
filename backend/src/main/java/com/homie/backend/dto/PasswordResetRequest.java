package com.homie.backend.dto;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;
@Data public class PasswordResetRequest {
    @NotBlank @jakarta.validation.constraints.Email private String email;
    @NotBlank @Size(min = 32, max = 256) private String resetToken;
    @NotBlank @Size(min = 8, max = 72) private String password;
}
