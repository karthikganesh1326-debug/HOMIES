package com.homie.backend.service;

import com.homie.backend.entity.User;
import com.homie.backend.repository.FollowRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class PrivacyService {
    private final FollowRepository followRepository;

    public boolean canView(User owner, Long viewerId) {
        return !owner.isPrivateAccount() || owner.getId().equals(viewerId)
                || followRepository.findByFollower_IdAndFollowing_IdAndStatus(viewerId, owner.getId(), "ACCEPTED").isPresent();
    }

    public void requireCanView(User owner, Long viewerId) {
        if (!canView(owner, viewerId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "This account is private");
    }
}
