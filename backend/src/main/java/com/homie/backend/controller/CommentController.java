package com.homie.backend.controller;

import com.homie.backend.service.PostService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/comments")
@RequiredArgsConstructor
public class CommentController {
    private final PostService postService;

    @DeleteMapping("/{commentId}")
    public void deleteComment(@PathVariable Long commentId, Authentication authentication) {
        postService.deleteComment(authentication.getName(), commentId);
    }
}
