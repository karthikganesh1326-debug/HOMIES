package com.homie.backend.service;

import com.homie.backend.entity.User;
import com.homie.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AccountDataDeletionService {
    private final UserRepository userRepository;
    private final PostRepository postRepository;
    private final PostCommentRepository postCommentRepository;
    private final PostLikeRepository postLikeRepository;
    private final PostSaveRepository postSaveRepository;
    private final ReelRepository reelRepository;
    private final ReelLikeRepository reelLikeRepository;
    private final StoryRepository storyRepository;
    private final FollowRepository followRepository;
    private final HomiePaymentRepository paymentRepository;
    private final AuthOtpRepository authOtpRepository;

    @Transactional
    public void deleteOwnAccount(String authenticatedEmail) {
        User user = userRepository.findByEmailIgnoreCase(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        Long userId = user.getId();

        // Remove authored interactions and interactions attached to content owned by the account.
        postCommentRepository.deleteAllByPost_User_Id(userId);
        postCommentRepository.deleteAllByUser_Id(userId);
        postLikeRepository.deleteAllByPost_User_Id(userId);
        postLikeRepository.deleteAllByUser_Id(userId);
        postSaveRepository.deleteAllByPost_User_Id(userId);
        postSaveRepository.deleteAllByUser_Id(userId);
        reelLikeRepository.deleteAllByReel_User_Id(userId);
        reelLikeRepository.deleteAllByUser_Id(userId);

        // Media is stored inline in these database rows, not in a separate filesystem store.
        postRepository.deleteAllByUser_Id(userId);
        reelRepository.deleteAllByUser_Id(userId);
        storyRepository.deleteAllByUser_Id(userId);

        // Follow rows also contain private-account requests.
        followRepository.deleteAllByFollower_Id(userId);
        followRepository.deleteAllByFollowing_Id(userId);
        paymentRepository.deleteAllByUser_Id(userId);
        authOtpRepository.deleteAllByEmail(user.getEmail());
        userRepository.delete(user);
    }
}
