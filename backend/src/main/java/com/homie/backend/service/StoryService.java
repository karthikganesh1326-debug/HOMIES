package com.homie.backend.service;

import com.homie.backend.dto.PostResponse;
import com.homie.backend.dto.StoryCreateRequest;
import com.homie.backend.dto.StoryResponse;
import com.homie.backend.entity.Story;
import com.homie.backend.entity.User;
import com.homie.backend.repository.StoryRepository;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.repository.FollowRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@RequiredArgsConstructor
public class StoryService {
    private final StoryRepository storyRepository;
    private final UserRepository userRepository;
    private final FollowRepository followRepository;
    private static final java.time.Duration STORY_LIFETIME = java.time.Duration.ofHours(24);

    @Transactional(readOnly = true)
    public List<StoryResponse> getStories(String email) {
        User viewer = getUser(email);
        java.util.Set<Long> visibleUserIds = new java.util.HashSet<>(followRepository.findAcceptedFollowingIdsByFollowerId(viewer.getId()));
        visibleUserIds.add(viewer.getId());
        return storyRepository.findAllByUser_IdInAndCreatedAtAfterOrderByCreatedAtAsc(visibleUserIds, java.time.Instant.now().minus(STORY_LIFETIME))
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public StoryResponse getStory(String email, Long storyId) {
        User viewer = getUser(email);
        Story story = storyRepository.findById(storyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Story not found"));
        if (story.getCreatedAt().isBefore(java.time.Instant.now().minus(STORY_LIFETIME))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Story not found");
        }
        Long authorId = story.getUser().getId();
        if (!authorId.equals(viewer.getId()) && followRepository.findByFollower_IdAndFollowing_IdAndStatus(viewer.getId(), authorId, "ACCEPTED").isEmpty()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You must follow this user to view their story");
        }
        return toResponse(story);
    }

    @Transactional
    public void deleteStory(String email, Long storyId) {
        User user = getUser(email);
        Story story = storyRepository.findById(storyId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Story not found"));
        if (!story.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own story");
        }
        storyRepository.delete(story);
    }

    @Transactional
    public StoryResponse createStory(String email, StoryCreateRequest request) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        Story story = new Story();
        story.setUser(user);
        story.setImage(request.image());
        return toResponse(storyRepository.save(story));
    }

    private StoryResponse toResponse(Story story) {
        User author = story.getUser();
        return new StoryResponse(story.getId(), new PostResponse.UserSummary(author.getId(), author.getUsername(), author.getProfile()), story.getImage(), story.getCreatedAt());
    }

    private User getUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
