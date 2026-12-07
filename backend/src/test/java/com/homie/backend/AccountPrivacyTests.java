package com.homie.backend;

import com.homie.backend.entity.*;
import com.homie.backend.repository.*;
import com.homie.backend.security.JwtService;
import com.homie.backend.service.PostService;
import com.homie.backend.dto.PostCreateRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AccountPrivacyTests {
    @Autowired private MockMvc mvc;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository users;
    @Autowired private FollowRepository follows;
    @Autowired private PostRepository posts;
    @Autowired private ReelRepository reels;
    @Autowired private StoryRepository stories;
    @Autowired private PostService postService;

    @Test
    void privateContentRequiresAnApprovedFollowerAndRequestsCanBeAcceptedOrCancelled() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User owner = user("privacy_owner_" + suffix);
        User requester = user("privacy_requester_" + suffix);
        User stranger = user("privacy_stranger_" + suffix);
        User publicUser = user("privacy_public_" + suffix);
        User rejectedUser = user("privacy_rejected_" + suffix);
        owner.setPrivateAccount(true);
        users.save(owner);

        Post privatePost = createPost(owner);
        Reel privateReel = reel(owner);
        Story privateStory = story(owner);
        Post publicPost = createPost(publicUser);
        Story publicStory = story(publicUser);
        String ownerToken = token(owner);
        String requesterToken = token(requester);
        String strangerToken = token(stranger);

        mvc.perform(get("/api/posts").header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.hasItem(publicPost.getId().intValue())))
                .andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem(privatePost.getId().intValue()))));
        mvc.perform(get("/api/reels").header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem(privateReel.getId().intValue()))));
        mvc.perform(get("/api/stories/" + privateStory.getId()).header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/stories").header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem(privateStory.getId().intValue()))));

        mvc.perform(post("/api/follows/" + owner.getId()).header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk()).andExpect(content().string("REQUESTED"));
        mvc.perform(get("/api/follows/" + owner.getId() + "/status").header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk()).andExpect(content().string("PENDING"));
        mvc.perform(get("/api/posts").header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem(privatePost.getId().intValue()))));

        mvc.perform(delete("/api/follows/" + owner.getId()).header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/follows/" + owner.getId() + "/status").header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk()).andExpect(content().string("NONE"));
        mvc.perform(post("/api/follows/" + owner.getId()).header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk()).andExpect(content().string("REQUESTED"));

        mvc.perform(post("/api/follows/" + owner.getId()).header("Authorization", "Bearer " + token(rejectedUser)))
                .andExpect(status().isOk()).andExpect(content().string("REQUESTED"));
        mvc.perform(delete("/api/follows/requests/" + rejectedUser.getId()).header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/follows/" + owner.getId() + "/status").header("Authorization", "Bearer " + token(rejectedUser)))
                .andExpect(status().isOk()).andExpect(content().string("NONE"));
        mvc.perform(get("/api/follows/requests").header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].followerId").value(requester.getId()));

        mvc.perform(post("/api/follows/requests/" + requester.getId() + "/accept").header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/posts").header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.hasItem(privatePost.getId().intValue())));
        mvc.perform(get("/api/reels").header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.hasItem(privateReel.getId().intValue())));
        mvc.perform(get("/api/stories/" + privateStory.getId()).header("Authorization", "Bearer " + requesterToken))
                .andExpect(status().isOk());
        mvc.perform(get("/api/stories/" + publicStory.getId()).header("Authorization", "Bearer " + strangerToken))
                .andExpect(status().isForbidden());

        assertEquals("ACCEPTED", follows.findByFollower_IdAndFollowing_Id(requester.getId(), owner.getId()).orElseThrow().getStatus());
    }

    @Test
    void privacySettingDefaultsPublicAndIsUpdatedOnlyForAuthenticatedOwner() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User account = user("privacy_setting_" + suffix);
        User other = user("privacy_other_" + suffix);
        assertFalse(account.isPrivateAccount());
        mvc.perform(put("/api/users/privacy").header("Authorization", "Bearer " + token(account))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"privateAccount\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.privateAccount").value(true));
        assertTrue(users.findById(account.getId()).orElseThrow().isPrivateAccount());
        mvc.perform(put("/api/users/privacy").header("Authorization", "Bearer " + token(other))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"privateAccount\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.privateAccount").value(false));
        assertTrue(users.findById(account.getId()).orElseThrow().isPrivateAccount());
    }

    @Test
    void switchingToPublicApprovesExistingRequestsAndCropPayloadKeepsTheOriginal() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        User owner = user("privacy_switch_" + suffix);
        User follower = user("privacy_waiter_" + suffix);
        User outsider = user("privacy_outsider_" + suffix);
        owner.setPrivateAccount(true);
        users.save(owner);
        Post privatePost = createPost(owner);
        Story privateStory = story(owner);
        String ownerToken = token(owner);
        String followerToken = token(follower);
        String outsiderToken = token(outsider);

        mvc.perform(post("/api/follows/" + owner.getId()).header("Authorization", "Bearer " + followerToken))
                .andExpect(status().isOk()).andExpect(content().string("REQUESTED"));
        mvc.perform(put("/api/users/privacy").header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"privateAccount\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.privateAccount").value(false));
        mvc.perform(get("/api/follows/" + owner.getId() + "/status").header("Authorization", "Bearer " + followerToken))
                .andExpect(status().isOk()).andExpect(content().string("ACCEPTED"));
        mvc.perform(get("/api/posts").header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.hasItem(privatePost.getId().intValue())));

        mvc.perform(put("/api/users/privacy").header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"privateAccount\":true}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.privateAccount").value(true));
        mvc.perform(get("/api/posts").header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$[*].id").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem(privatePost.getId().intValue()))));
        mvc.perform(get("/api/stories/" + privateStory.getId()).header("Authorization", "Bearer " + outsiderToken))
                .andExpect(status().isForbidden());

        String original = "data:image/png;base64,original-source";
        String cropped = "data:image/jpeg;base64,cropped-output";
        var response = postService.createPost(owner.getEmail(), new PostCreateRequest(cropped, original, "crop test"));
        Post saved = posts.findById(response.id()).orElseThrow();
        assertEquals(cropped, saved.getImage());
        assertEquals(original, saved.getOriginalImage());
    }

    private User user(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        return users.saveAndFlush(User.builder().username(prefix).email(prefix + "-" + suffix + "@example.test").password("test-hash").build());
    }
    private String token(User user) { return jwtService.generateToken(user.getEmail()); }
    private Post createPost(User owner) {
        Post post = new Post(); post.setUser(owner); post.setImage("data:image/png;base64,dGVzdA==");
        return posts.saveAndFlush(post);
    }
    private Reel reel(User owner) {
        Reel reel = new Reel(); reel.setUser(owner); reel.setVideo("data:video/mp4;base64,dGVzdA==");
        return reels.saveAndFlush(reel);
    }
    private Story story(User owner) {
        Story story = new Story(); story.setUser(owner); story.setImage("data:image/png;base64,dGVzdA==");
        return stories.saveAndFlush(story);
    }
}
