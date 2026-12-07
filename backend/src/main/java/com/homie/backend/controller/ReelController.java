package com.homie.backend.controller;

import com.homie.backend.dto.ReelResponse;
import com.homie.backend.service.ReelService;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@RestController
@RequestMapping("/api/reels")
@RequiredArgsConstructor
@Validated
public class ReelController {
    public static final long MAX_REEL_FILE_SIZE_BYTES = 100L * 1024 * 1024;
    private final ReelService reelService;

    @GetMapping
    public List<ReelResponse> getReels(Authentication authentication) {
        return reelService.getReels(authentication.getName());
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ReelResponse createReel(
            @RequestParam("video") MultipartFile video,
            @RequestParam(value = "caption", required = false) @Size(max = 2200) String caption,
            Authentication authentication) {
        if (video.getSize() > MAX_REEL_FILE_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Video uploads must be 100 MB or smaller");
        }
        if (video.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a video to upload");
        }
        String contentType = video.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("video/")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded file must be a video");
        }
        try {
            return reelService.createReel(authentication.getName(), video.getBytes(), contentType, caption);
        } catch (java.io.IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Could not read the uploaded video");
        }
    }

    @PostMapping("/{id}/like")
    public ReelResponse toggleLike(@PathVariable Long id, Authentication authentication) {
        return reelService.toggleLike(authentication.getName(), id);
    }

    @PostMapping("/{id}/view")
    public ReelResponse recordView(@PathVariable Long id, Authentication authentication) {
        return reelService.recordView(authentication.getName(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteReel(@PathVariable Long id, Authentication authentication) {
        reelService.deleteReel(authentication.getName(), id);
    }
}
