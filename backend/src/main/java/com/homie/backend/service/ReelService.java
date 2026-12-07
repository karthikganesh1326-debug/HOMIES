package com.homie.backend.service;

import com.homie.backend.dto.*;
import com.homie.backend.entity.*;
import com.homie.backend.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Base64;

@Service
@RequiredArgsConstructor
public class ReelService {
    private final ReelRepository reelRepository;
    private final ReelLikeRepository reelLikeRepository;
    private final UserRepository userRepository;
    private final PrivacyService privacyService;

    @Transactional(readOnly = true)
    public List<ReelResponse> getReels(String email) {
        User viewer = getUser(email);
        return reelRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(reel -> privacyService.canView(reel.getUser(), viewer.getId()))
                .map(reel -> toResponse(reel, viewer.getId())).toList();
    }

    @Transactional
    public ReelResponse createReel(String email, byte[] video, String contentType, String caption) {
        Reel reel = new Reel();
        reel.setUser(getUser(email));
        reel.setVideo("data:" + contentType + ";base64," + Base64.getEncoder().encodeToString(video));
        reel.setCaption(caption == null ? "" : caption.trim());
        return toResponse(reelRepository.save(reel), reel.getUser().getId());
    }

    @Transactional
    public ReelResponse toggleLike(String email, Long id) {
        User user = getUser(email);
        Reel reel = getVisibleReel(id, user);
        var existing = reelLikeRepository.findByReel_IdAndUser_Id(id, user.getId());
        if (existing.isPresent()) reelLikeRepository.delete(existing.get());
        else {
            ReelLike like = new ReelLike();
            like.setReel(reel);
            like.setUser(user);
            reelLikeRepository.save(like);
        }
        return toResponse(reel, user.getId());
    }

    @Transactional
    public ReelResponse recordView(String email, Long id) {
        User viewer = getUser(email);
        Reel reel = getVisibleReel(id, viewer);
        reel.setViews(reel.getViews() + 1);
        return toResponse(reelRepository.save(reel), viewer.getId());
    }

    @Transactional
    public void deleteReel(String email, Long id) {
        User user = getUser(email);
        Reel reel = getReel(id);
        if (!reel.getUser().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own reel");
        }
        reelLikeRepository.deleteAllByReel_Id(id);
        reelRepository.delete(reel);
    }

    private ReelResponse toResponse(Reel reel, Long viewerId) {
        User author = reel.getUser();
        return new ReelResponse(reel.getId(), new PostResponse.UserSummary(author.getId(), author.getUsername(), author.getProfile()),
                reel.getVideo(), reel.getCaption(), reelLikeRepository.countByReel_Id(reel.getId()),
                reelLikeRepository.existsByReel_IdAndUser_Id(reel.getId(), viewerId), 0, reel.getViews(), reel.getCreatedAt());
    }

    private User getUser(String email) {
        return userRepository.findByEmailIgnoreCase(email).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Reel getReel(Long id) {
        return reelRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Reel not found"));
    }

    private Reel getVisibleReel(Long id, User viewer) {
        Reel reel = getReel(id);
        privacyService.requireCanView(reel.getUser(), viewer.getId());
        return reel;
    }
}
