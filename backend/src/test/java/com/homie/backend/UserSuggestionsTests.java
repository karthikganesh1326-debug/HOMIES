package com.homie.backend;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.homie.backend.entity.Follow;
import com.homie.backend.entity.User;
import com.homie.backend.repository.FollowRepository;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UserSuggestionsTests {
    @Autowired private MockMvc mvc;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;
    @Autowired private FollowRepository followRepository;
    @Autowired private ObjectMapper objectMapper;

    @Test
    void suggestionsArePagedAndExcludeSelfAcceptedAndPendingFollows() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "");
        User current = user("suggest_owner_" + suffix);
        User followed = user("suggest_followed_" + suffix);
        User pending = user("suggest_pending_" + suffix);
        User availableOne = user("suggest_available_one_" + suffix);
        User availableTwo = user("suggest_available_two_" + suffix);
        userRepository.save(current);
        userRepository.save(followed);
        userRepository.save(pending);
        userRepository.save(availableOne);
        userRepository.save(availableTwo);

        saveFollow(current, followed, "ACCEPTED");
        saveFollow(current, pending, "PENDING");

        String token = jwtService.generateToken(current.getEmail());
        JsonNode page = objectMapper.readTree(mvc.perform(get("/api/users/suggestions")
                        .param("page", "0").param("size", "20")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());

        assertEquals(0, page.get("number").asInt());
        assertTrue(page.get("size").asInt() <= 20);
        Set<Long> ids = new HashSet<>();
        page.get("content").forEach(user -> ids.add(user.get("id").asLong()));
        assertFalse(ids.contains(current.getId()));
        assertFalse(ids.contains(followed.getId()));
        assertFalse(ids.contains(pending.getId()));
        assertTrue(ids.contains(availableOne.getId()));
        assertTrue(ids.contains(availableTwo.getId()));

        JsonNode secondPage = objectMapper.readTree(mvc.perform(get("/api/users/suggestions")
                        .param("page", "1").param("size", "20")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
        secondPage.get("content").forEach(user -> assertFalse(ids.contains(user.get("id").asLong())));
    }

    private User user(String username) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(username + "@example.test");
        user.setPassword("test-password");
        return user;
    }

    private void saveFollow(User follower, User following, String status) {
        Follow follow = new Follow();
        follow.setFollower(follower);
        follow.setFollowing(following);
        follow.setStatus(status);
        followRepository.save(follow);
    }
}
