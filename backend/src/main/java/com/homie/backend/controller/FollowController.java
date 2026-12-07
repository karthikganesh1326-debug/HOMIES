package com.homie.backend.controller;

import com.homie.backend.entity.Follow;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.service.FollowService;
import com.homie.backend.dto.FollowResponse;
import com.homie.backend.dto.FollowRequestResponse;

import lombok.RequiredArgsConstructor;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/follows")
@RequiredArgsConstructor
public class FollowController {

    private final FollowService followService;
    private final UserRepository userRepository;

    @PostMapping("/{followingId}")
    public String followUser(
            @PathVariable Long followingId,
            Authentication authentication) {

        String email = authentication.getName();

        Long followerId = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();

        return followService.followUser(followerId, followingId);
    }

    @DeleteMapping("/{followingId}")
    public String unfollowUser(
            @PathVariable Long followingId,
            Authentication authentication) {

        String email = authentication.getName();

        Long followerId = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();

        followService.unfollowUser(followerId, followingId);

        return "User unfollowed successfully";
    }

    @GetMapping("/{userId}/followers")
    public List<FollowResponse> getFollowers(@PathVariable Long userId) {
        return followService.getFollowers(userId).stream()
                .map(follow -> new FollowResponse(follow.getFollower().getId(), follow.getFollowing().getId())).toList();
    }

    @GetMapping("/{followingId}/status")
    public String getStatus(@PathVariable Long followingId, Authentication authentication) {
        Long followerId = userRepository.findByEmail(authentication.getName()).orElseThrow().getId();
        return followService.getStatus(followerId, followingId);
    }

    @GetMapping("/requests")
    public List<FollowRequestResponse> getRequests(Authentication authentication) {
        Long ownerId = userRepository.findByEmail(authentication.getName()).orElseThrow().getId();
        return followService.getRequests(ownerId);
    }

    @PostMapping("/requests/{followerId}/accept")
    public void acceptRequest(@PathVariable Long followerId, Authentication authentication) {
        Long ownerId = userRepository.findByEmail(authentication.getName()).orElseThrow().getId();
        followService.acceptRequest(ownerId, followerId);
    }

    @DeleteMapping("/requests/{followerId}")
    public void rejectRequest(@PathVariable Long followerId, Authentication authentication) {
        Long ownerId = userRepository.findByEmail(authentication.getName()).orElseThrow().getId();
        followService.rejectRequest(ownerId, followerId);
    }

    @GetMapping("/{userId}/following")
    public List<FollowResponse> getFollowing(@PathVariable Long userId) {
        return followService.getFollowing(userId).stream()
                .map(follow -> new FollowResponse(follow.getFollower().getId(), follow.getFollowing().getId())).toList();
    }
    @DeleteMapping("/followers/{followerId}")
    public String removeFollower(
            @PathVariable Long followerId,
            Authentication authentication) {

        String email = authentication.getName();

        Long userId = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"))
                .getId();

        followService.removeFollower(userId, followerId);

        return "Follower removed successfully";
    }
}
