package com.homie.backend;

import com.homie.backend.controller.PostController;
import com.homie.backend.controller.ReelController;
import com.homie.backend.controller.StoryController;
import com.homie.backend.entity.*;
import com.homie.backend.repository.*;
import com.homie.backend.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.time.Instant;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class StoryVisibilityAndDeletionTests {
    @Autowired private UserRepository userRepository;
    @Autowired private FollowService followService;
    @Autowired private StoryService storyService;
    @Autowired private StoryRepository storyRepository;
    @Autowired private PostRepository postRepository;
    @Autowired private PostLikeRepository postLikeRepository;
    @Autowired private PostSaveRepository postSaveRepository;
    @Autowired private PostCommentRepository postCommentRepository;
    @Autowired private PostService postService;
    @Autowired private ReelRepository reelRepository;
    @Autowired private ReelLikeRepository reelLikeRepository;
    @Autowired private ReelService reelService;
    @Autowired private org.springframework.test.web.servlet.MockMvc authenticatedMvc;
    @Autowired private com.homie.backend.security.JwtService jwtService;

    @Test
    void storyListAndDirectAccessAreLimitedToSelfAndFollowedAccounts() throws Exception {
        String suffix = suffix();
        User viewer = user("story_viewer_" + suffix, "story-viewer-" + suffix + "@example.test");
        User followed = user("story_followed_" + suffix, "story-followed-" + suffix + "@example.test");
        User stranger = user("story_stranger_" + suffix, "story-stranger-" + suffix + "@example.test");
        Story ownStory = story(viewer);
        Story followedStory = story(followed);
        Story strangerStory = story(stranger);

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new StoryController(storyService)).build();
        var auth = auth(viewer);
        mvc.perform(get("/api/stories").principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.contains(ownStory.getId().intValue())));
        mvc.perform(get("/api/stories/" + strangerStory.getId()).principal(auth))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/stories/" + ownStory.getId()).principal(auth))
                .andExpect(status().isOk());

        followService.followUser(viewer.getId(), followed.getId());
        mvc.perform(get("/api/stories").principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.containsInAnyOrder(
                        ownStory.getId().intValue(), followedStory.getId().intValue())));
        mvc.perform(get("/api/stories/" + followedStory.getId()).principal(auth))
                .andExpect(status().isOk());

        followService.unfollowUser(viewer.getId(), followed.getId());
        mvc.perform(get("/api/stories").principal(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.contains(ownStory.getId().intValue())));
        mvc.perform(get("/api/stories/" + followedStory.getId()).principal(auth))
                .andExpect(status().isForbidden());
    }

    @Test
    void expiredStoriesAreExcludedFromListsAndDirectAccess() throws Exception {
        String suffix = suffix();
        User owner = user("expired_story_owner_" + suffix, "expired-story-owner-" + suffix + "@example.test");
        Story activeStory = story(owner);
        Story expiredStory = new Story();
        expiredStory.setUser(owner);
        expiredStory.setImage("data:image/png;base64,expired");
        expiredStory.setCreatedAt(Instant.now().minus(Duration.ofHours(25)));
        expiredStory = storyRepository.saveAndFlush(expiredStory);

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new StoryController(storyService)).build();
        mvc.perform(get("/api/stories").principal(auth(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.contains(activeStory.getId().intValue())));
        mvc.perform(get("/api/stories/" + expiredStory.getId()).principal(auth(owner)))
                .andExpect(status().isNotFound());
    }

    @Test
    void storyDeletionChecksOwnershipAndRemovesOnlyTheSelectedStory() throws Exception {
        String suffix = suffix();
        User owner = user("story_owner_" + suffix, "story-owner-" + suffix + "@example.test");
        User otherOwner = user("story_other_owner_" + suffix, "story-other-owner-" + suffix + "@example.test");
        User attacker = user("story_attacker_" + suffix, "story-attacker-" + suffix + "@example.test");
        Story ownerStory = story(owner);
        Story otherStory = story(otherOwner);

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new StoryController(storyService)).build();
        mvc.perform(delete("/api/stories/" + ownerStory.getId()).principal(auth(attacker)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/stories/999999999").principal(auth(owner)))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/stories/" + ownerStory.getId()).principal(auth(owner)))
                .andExpect(status().isNoContent());

        assertFalse(storyRepository.existsById(ownerStory.getId()));
        Story stillStored = storyRepository.findById(otherStory.getId()).orElseThrow();
        assertEquals(otherOwner.getId(), stillStored.getUser().getId());
        assertEquals(otherStory.getImage(), stillStored.getImage());
        mvc.perform(get("/api/stories").principal(auth(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void storyDeleteUsesJwtAndReturnsSpecificAuthenticationResponses() throws Exception {
        String suffix = suffix();
        User owner = user("jwt_story_owner_" + suffix, "jwt-story-owner-" + suffix + "@example.test");
        User other = user("jwt_story_other_" + suffix, "jwt-story-other-" + suffix + "@example.test");
        Story story = story(owner);
        String ownerToken = jwtService.generateToken(owner.getEmail());
        String otherToken = jwtService.generateToken(other.getEmail());

        authenticatedMvc.perform(delete("/api/stories/" + story.getId()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Authentication required"));
        authenticatedMvc.perform(delete("/api/stories/" + story.getId())
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid or expired token"));
        authenticatedMvc.perform(delete("/api/stories/" + story.getId())
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can only delete your own story"));
        authenticatedMvc.perform(delete("/api/stories/999999999")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Story not found"));
        authenticatedMvc.perform(delete("/api/stories/" + story.getId())
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void postDeletionEnforcesOwnershipAndRemovesDependencies() throws Exception {
        String suffix = suffix();
        User owner = user("post_owner_" + suffix, "post-owner-" + suffix + "@example.test");
        User other = user("post_other_" + suffix, "post-other-" + suffix + "@example.test");
        Post post = new Post();
        post.setUser(owner);
        post.setImage("data:image/png;base64,dGVzdA==");
        post.setCaption("delete me");
        post = postRepository.saveAndFlush(post);

        PostLike like = new PostLike(); like.setPost(post); like.setUser(other); postLikeRepository.save(like);
        PostSave save = new PostSave(); save.setPost(post); save.setUser(other); postSaveRepository.save(save);
        PostComment comment = new PostComment(); comment.setPost(post); comment.setUser(other); comment.setContent("comment"); postCommentRepository.save(comment);
        postRepository.flush();

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new PostController(postService)).build();
        mvc.perform(delete("/api/posts/" + post.getId()).principal(auth(other)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/posts/999999999").principal(auth(owner)))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/posts/" + post.getId()).principal(auth(owner)))
                .andExpect(status().isOk());
        assertFalse(postRepository.existsById(post.getId()));
        assertEquals(0, postLikeRepository.countByPost_Id(post.getId()));
        assertEquals(0, postSaveRepository.existsByPost_IdAndUser_Id(post.getId(), other.getId()) ? 1 : 0);
        assertEquals(0, postCommentRepository.countByPost_Id(post.getId()));
    }

    @Test
    void reelDeletionEnforcesOwnershipAndRemovesLikesAndStoredReel() throws Exception {
        String suffix = suffix();
        User owner = user("reel_owner_" + suffix, "reel-owner-" + suffix + "@example.test");
        User other = user("reel_other_" + suffix, "reel-other-" + suffix + "@example.test");
        Reel reel = new Reel();
        reel.setUser(owner);
        reel.setVideo("data:video/mp4;base64,dGVzdA==");
        reel.setCaption("delete me");
        reel.setViews(4);
        reel = reelRepository.saveAndFlush(reel);
        ReelLike like = new ReelLike(); like.setReel(reel); like.setUser(other); reelLikeRepository.save(like);
        reelRepository.flush();

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new ReelController(reelService)).build();
        mvc.perform(delete("/api/reels/" + reel.getId()).principal(auth(other)))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/reels/999999999").principal(auth(owner)))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/reels/" + reel.getId()).principal(auth(owner)))
                .andExpect(status().isNoContent());
        assertFalse(reelRepository.existsById(reel.getId()));
        assertEquals(0, reelLikeRepository.countByReel_Id(reel.getId()));
    }

    private User user(String username, String email) {
        return userRepository.saveAndFlush(User.builder().username(username).email(email).password("test-hash").build());
    }

    private Story story(User user) {
        Story story = new Story();
        story.setUser(user);
        story.setImage("data:image/png;base64,dGVzdA==");
        return storyRepository.saveAndFlush(story);
    }

    private static UsernamePasswordAuthenticationToken auth(User user) {
        return new UsernamePasswordAuthenticationToken(user.getEmail(), null, List.of());
    }

    private static String suffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }
}
