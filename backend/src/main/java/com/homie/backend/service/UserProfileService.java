
package com.homie.backend.service;

import com.homie.backend.dto.UserProfileRequest;
import com.homie.backend.entity.User;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.repository.FollowRepository;
import com.homie.backend.entity.Follow;
import com.homie.backend.dto.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserProfileService {

    private final UserRepository userRepository;
    private final FollowRepository followRepository;

    public UserResponse updateProfile(String email, UserProfileRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (request.username() != null && !request.username().isBlank()) {
            String username = request.username().trim();
            if (!username.equalsIgnoreCase(user.getUsername()) && userRepository.existsByUsernameIgnoreCase(username)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
            }
            user.setUsername(username);
        }

        if (request.name() != null) user.setName(request.name().trim());
        if (request.bio() != null) user.setBio(request.bio().trim());
        if (request.profile() != null) user.setProfile(request.profile());

        User saved = userRepository.save(user);
        return new UserResponse(saved.getId(), saved.getUsername(), saved.getEmail(), saved.getName(), saved.getBio(), saved.getProfile(), saved.isPrivateAccount(), saved.isVerified());
    }

    @Transactional
    public UserResponse updatePrivacy(String email, Boolean privateAccount) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        user.setPrivateAccount(privateAccount);
        if (!privateAccount) {
            followRepository.findByFollowing_IdAndStatus(user.getId(), "PENDING").forEach(request -> request.setStatus("ACCEPTED"));
        }
        User saved = userRepository.save(user);
        if (!privateAccount) followRepository.flush();
        return new UserResponse(saved.getId(), saved.getUsername(), saved.getEmail(), saved.getName(), saved.getBio(), saved.getProfile(), saved.isPrivateAccount(), saved.isVerified());
    }
}
