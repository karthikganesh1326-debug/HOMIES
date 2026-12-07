package com.homie.backend.controller;

import com.homie.backend.dto.StoryCreateRequest;
import com.homie.backend.dto.StoryResponse;
import com.homie.backend.service.StoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/stories")
@RequiredArgsConstructor
public class StoryController {
    private final StoryService storyService;

    @GetMapping
    public List<StoryResponse> getStories(Authentication authentication) {
        return storyService.getStories(authentication.getName());
    }

    @GetMapping("/{storyId}")
    public StoryResponse getStory(@PathVariable Long storyId, Authentication authentication) {
        return storyService.getStory(authentication.getName(), storyId);
    }

    @PostMapping
    public StoryResponse createStory(@Valid @RequestBody StoryCreateRequest request, Authentication authentication) {
        return storyService.createStory(authentication.getName(), request);
    }

    @DeleteMapping("/{storyId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStory(@PathVariable Long storyId, Authentication authentication) {
        storyService.deleteStory(authentication.getName(), storyId);
    }
}
