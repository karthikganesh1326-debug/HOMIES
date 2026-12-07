package com.homie.backend.controller;

import com.homie.backend.dto.*;
import com.homie.backend.service.PostService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {
    private final PostService postService;

    @GetMapping
    public List<PostResponse> getPosts(Authentication authentication) {
        return postService.getPosts(authentication.getName());
    }

    @PostMapping
    public PostResponse createPost(@Valid @RequestBody PostCreateRequest request, Authentication authentication) {
        return postService.createPost(authentication.getName(), request);
    }

    @PutMapping("/{postId}")
    public PostResponse updatePost(@PathVariable Long postId, @Valid @RequestBody PostUpdateRequest request, Authentication authentication) {
        return postService.updatePost(authentication.getName(), postId, request);
    }

    @DeleteMapping("/{postId}")
    public void deletePost(@PathVariable Long postId, Authentication authentication) {
        postService.deletePost(authentication.getName(), postId);
    }

    @PostMapping("/{postId}/like")
    public PostResponse toggleLike(@PathVariable Long postId, Authentication authentication) {
        return postService.toggleLike(authentication.getName(), postId);
    }

    @PostMapping("/{postId}/save")
    public PostResponse toggleSave(@PathVariable Long postId, Authentication authentication) {
        return postService.toggleSave(authentication.getName(), postId);
    }

    @GetMapping("/{postId}/comments")
    public List<CommentResponse> getComments(@PathVariable Long postId, Authentication authentication) {
        return postService.getComments(authentication.getName(), postId);
    }

    @PostMapping("/{postId}/comments")
    public CommentResponse addComment(@PathVariable Long postId, @Valid @RequestBody CommentCreateRequest request, Authentication authentication) {
        return postService.addComment(authentication.getName(), postId, request);
    }
}
