package com.homie.backend.service;

import com.homie.backend.entity.Follow;
import com.homie.backend.repository.FollowRepository;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.entity.User;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import com.homie.backend.dto.FollowRequestResponse;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FollowService {

    private final FollowRepository followRepository;
    private final UserRepository userRepository;

    @Transactional
    public String followUser(Long followerId, Long followingId) {

        if (followerId.equals(followingId)) {
            throw new ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "You cannot follow yourself");
        }

        var existing = followRepository.findByFollower_IdAndFollowing_Id(followerId, followingId);
        if (existing.isPresent()) return existing.get().getStatus().equals("ACCEPTED") ? "FOLLOWING" : "REQUESTED";

        User follower = userRepository.findById(followerId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        User following = userRepository.findById(followingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        Follow follow = new Follow();
        follow.setFollower(follower);
        follow.setFollowing(following);
        follow.setStatus(following.isPrivateAccount() ? "PENDING" : "ACCEPTED");

        followRepository.save(follow);
        return follow.getStatus().equals("PENDING") ? "REQUESTED" : "FOLLOWING";
    }

    public void unfollowUser(Long followerId, Long followingId) {

        Follow follow = followRepository
                .findByFollower_IdAndFollowing_Id(followerId, followingId)
                .orElseThrow(() -> new RuntimeException("Follow not found"));

        followRepository.delete(follow);
    }

    public List<Follow> getFollowers(Long userId) {
        return followRepository.findByFollowing_IdAndStatus(userId, "ACCEPTED");
    }

    public List<Follow> getFollowing(Long userId) {
        return followRepository.findByFollower_IdAndStatus(userId, "ACCEPTED");
    }
    public void removeFollower(Long userId, Long followerId) {

        Follow follow = followRepository
                .findByFollower_IdAndFollowing_Id(followerId, userId)
                .orElseThrow(() -> new RuntimeException("Follower not found"));

        followRepository.delete(follow);
    }

    public String getStatus(Long followerId, Long followingId) {
        return followRepository.findByFollower_IdAndFollowing_Id(followerId, followingId)
                .map(Follow::getStatus).orElse("NONE");
    }

    public List<FollowRequestResponse> getRequests(Long ownerId) {
        return followRepository.findByFollowing_IdAndStatus(ownerId, "PENDING").stream().map(follow -> {
            User requester = follow.getFollower();
            return new FollowRequestResponse(requester.getId(), requester.getUsername(), requester.getName(), requester.getProfile());
        }).toList();
    }

    public void acceptRequest(Long ownerId, Long followerId) {
        Follow request = followRepository.findByFollower_IdAndFollowing_Id(followerId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Follow request not found"));
        if (!request.getStatus().equals("PENDING")) throw new ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT, "Follow request is not pending");
        request.setStatus("ACCEPTED");
        followRepository.save(request);
    }

    public void rejectRequest(Long ownerId, Long followerId) {
        Follow request = followRepository.findByFollower_IdAndFollowing_Id(followerId, ownerId)
                .orElseThrow(() -> new ResponseStatusException(org.springframework.http.HttpStatus.NOT_FOUND, "Follow request not found"));
        if (!request.getStatus().equals("PENDING")) throw new ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT, "Follow request is not pending");
        followRepository.delete(request);
    }
}
