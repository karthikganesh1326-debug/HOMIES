
package com.homie.backend.controller;

import com.homie.backend.dto.UserResponse;
import com.homie.backend.entity.User;
import com.homie.backend.repository.UserRepository;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/users")
public class UserController {

    private final UserRepository userRepository;

    @GetMapping
    public List<UserResponse> getUsers(Authentication authentication) {
        return userRepository.findAll().stream().map(user -> toResponse(user, null)).toList();
    }

    @GetMapping("/suggestions")
    public Page<UserResponse> getSuggestions(Authentication authentication,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "8") int size) {
        User currentUser = userRepository.findByEmailIgnoreCase(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(20, Math.max(1, size)));
        return userRepository.findSuggestions(currentUser.getId(), pageable)
                .map(user -> toResponse(user, null));
    }

    // Get logged-in user
    @GetMapping("/me")
    public UserResponse getCurrentUser(Authentication authentication) {

        String email = authentication.getName();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        return toResponse(user, user.getEmail());
    }

    // Get user by MySQL ID
    @GetMapping("/{id}")
    public UserResponse getUserById(@PathVariable Long id, Authentication authentication) {

        User user = userRepository.findById(id)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        return toResponse(user, user.getEmail().equalsIgnoreCase(authentication.getName()) ? user.getEmail() : null);
    }

    // Get user by username
    @GetMapping("/username/{username}")
    public UserResponse getUserByUsername(@PathVariable String username, Authentication authentication) {

        User user = userRepository.findByUsernameIgnoreCase(username)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "User not found"
                        )
                );

        return toResponse(user, null);
    }

    private UserResponse toResponse(User user, String email) {
        return new UserResponse(user.getId(), user.getUsername(), email, user.getName(), user.getBio(), user.getProfile(), user.isPrivateAccount(), user.isVerified());
    }
}
