package com.homie.backend.dto;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class OtpRequest {
    @NotBlank @Email @Size(max = 254) private String email;
    @Pattern(regexp = "^[0-9]{6}$", message = "Enter the 6-digit verification code") private String otp;
    @Size(min = 3, max = 30) private String username;
    @Size(min = 8, max = 72) private String password;
    @Size(min = 32, max = 256) private String resetToken;
}
