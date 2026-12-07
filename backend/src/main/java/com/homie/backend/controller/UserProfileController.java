
package com.homie.backend.controller;

import com.homie.backend.dto.UserProfileRequest;
import com.homie.backend.entity.User;
import com.homie.backend.service.UserProfileService;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.Valid;
import com.homie.backend.dto.UserResponse;
import com.homie.backend.dto.PrivacyRequest;
import com.homie.backend.dto.AccountDeletionRequest;
import com.homie.backend.dto.MessageResponse;
import com.homie.backend.service.AuthService;
import com.homie.backend.service.AccountDeletionWorkflowService;
import java.util.Map;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserProfileController {

    private final UserProfileService userProfileService;
    private final AuthService authService;
    private final AccountDeletionWorkflowService accountDeletionWorkflowService;

    @PutMapping("/profile")
    public UserResponse updateProfile(
            @Valid @RequestBody UserProfileRequest request,
            Authentication authentication
    ) {

        String email = authentication.getName();

        return userProfileService.updateProfile(email, request);
    }

    @PutMapping("/privacy")
    public UserResponse updatePrivacy(@Valid @RequestBody PrivacyRequest request, Authentication authentication) {
        return userProfileService.updatePrivacy(authentication.getName(), request.privateAccount());
    }

    @PostMapping("/me/delete/request-otp")
    public MessageResponse requestAccountDeletionOtp(Authentication authentication) {
        return authService.requestAccountDeletionOtp(authentication.getName());
    }

    @DeleteMapping("/me")
    public Map<String, String> deleteMyAccount(@Valid @RequestBody AccountDeletionRequest request,
                                                Authentication authentication) {
        accountDeletionWorkflowService.deleteOwnAccount(authentication.getName(), request.getOtp());
        return Map.of("message", "Your account and associated HOMIE data were deleted.");
    }
}
