package com.homie.backend;

import com.homie.backend.entity.User;
import com.homie.backend.controller.ReelController;
import com.homie.backend.controller.AuthController;
import com.homie.backend.controller.FollowController;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.service.AuthService;
import com.homie.backend.service.FollowService;
import com.homie.backend.service.ReelService;
import com.homie.backend.service.UserProfileService;
import com.homie.backend.service.AccountDeletionWorkflowService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Transactional
class UserProfileUpdateTests {
    @Autowired private UserRepository userRepository;
    @Autowired private UserProfileService userProfileService;
    @Autowired private AccountDeletionWorkflowService accountDeletionWorkflowService;
    @Autowired private ReelService reelService;
    @Autowired private AuthService authService;
    @Autowired private FollowService followService;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PasswordEncoder passwordEncoder;
    @Value("${spring.servlet.multipart.max-file-size}") private String maxFileSize;
    @Value("${spring.servlet.multipart.max-request-size}") private String maxRequestSize;

    @Test
    void profileEndpointReplacesPicturesWithoutCreatingUsersOrSharingPictures() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String firstEmail = "profile-first-" + suffix + "@example.test";
        String secondEmail = "profile-second-" + suffix + "@example.test";
        User first = userRepository.saveAndFlush(User.builder()
                .username("profile_first_" + suffix).email(firstEmail).password("test-hash").build());
        User second = userRepository.saveAndFlush(User.builder()
                .username("profile_second_" + suffix).email(secondEmail).password("test-hash").build());

        MockMvc mvc = MockMvcBuilders.standaloneSetup(new com.homie.backend.controller.UserProfileController(
                userProfileService, authService, accountDeletionWorkflowService)).build();
        var authentication = new UsernamePasswordAuthenticationToken(firstEmail, null, List.of());
        String firstPicture = "data:image/png;base64," + "a".repeat(700);
        String replacementPicture = "data:image/png;base64," + "b".repeat(900);
        String secondPicture = "data:image/png;base64," + "c".repeat(850);

        Integer profileCapacity = jdbcTemplate.queryForObject(
                "select character_maximum_length from information_schema.columns " +
                        "where table_schema = database() and table_name = 'users' and column_name = 'profile'",
                Integer.class);
        assertNotNull(profileCapacity);
        assertTrue(profileCapacity >= 5_000_000, "The MySQL profile column must hold validated image data URLs");

        mvc.perform(put("/api/users/profile").principal(authentication)
                        .contentType("application/json")
                        .content(profilePayload(first.getUsername(), firstPicture)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile").value(firstPicture));

        mvc.perform(put("/api/users/profile").principal(authentication)
                        .contentType("application/json")
                        .content(profilePayload(first.getUsername(), replacementPicture)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile").value(replacementPicture));

        var secondAuthentication = new UsernamePasswordAuthenticationToken(secondEmail, null, List.of());
        mvc.perform(put("/api/users/profile").principal(secondAuthentication)
                        .contentType("application/json")
                        .content(profilePayload(second.getUsername(), secondPicture)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.profile").value(secondPicture));

        userRepository.flush();
        User storedFirst = userRepository.findByEmailIgnoreCase(firstEmail).orElseThrow();
        User storedSecond = userRepository.findByEmailIgnoreCase(secondEmail).orElseThrow();
        assertEquals(first.getId(), storedFirst.getId());
        assertEquals(second.getId(), storedSecond.getId());
        assertEquals(replacementPicture, storedFirst.getProfile());
        assertEquals(secondPicture, storedSecond.getProfile());
    }

    @Test
    void reelMultipartUploadAcceptsNormalFileAndRejectsOversizedFile() throws Exception {
        assertEquals("100MB", maxFileSize);
        assertEquals("105MB", maxRequestSize);
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String email = "reel-test-" + suffix + "@example.test";
        User user = userRepository.saveAndFlush(User.builder()
                .username("reel_test_" + suffix).email(email).password("test-hash").build());
        var authentication = new UsernamePasswordAuthenticationToken(email, null, List.of());
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new ReelController(reelService)).build();

        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/reels")
                        .file(new MockMultipartFile("video", "clip.mp4", "video/mp4", new byte[1024]))
                        .param("caption", "A test reel")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.video").value(org.hamcrest.Matchers.startsWith("data:video/mp4;base64,")))
                .andExpect(jsonPath("$.user.id").value(user.getId()));

        MultipartFileStub oversized = new MultipartFileStub(ReelController.MAX_REEL_FILE_SIZE_BYTES + 1);
        var exception = assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> new ReelController(reelService).createReel(oversized, "", authentication));
        assertEquals(org.springframework.http.HttpStatus.PAYLOAD_TOO_LARGE, exception.getStatusCode());
    }

    @Test
    void authAndFollowEndpointsStillWork() throws Exception {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        String email = "auth-test-" + suffix + "@example.test";
        String username = "auth_test_" + suffix;
        MockMvc authMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService)).build();
        User follower = userRepository.saveAndFlush(User.builder().username(username).email(email)
                .password(passwordEncoder.encode("valid-test-password")).build());
        authMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"email\":\"" + email + "\",\"password\":\"valid-test-password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty());

        User followed = userRepository.saveAndFlush(User.builder()
                .username("followed_" + suffix).email("followed-" + suffix + "@example.test").password("test-hash").build());
        MockMvc followMvc = MockMvcBuilders.standaloneSetup(new FollowController(followService, userRepository)).build();
        var authentication = new UsernamePasswordAuthenticationToken(email, null, List.of());

        followMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/follows/" + followed.getId()).principal(authentication))
                .andExpect(status().isOk());
        followMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/follows/" + followed.getId() + "/followers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].followerId").value(follower.getId()));
        followMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/follows/" + followed.getId()).principal(authentication))
                .andExpect(status().isOk());
        followMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get("/api/follows/" + followed.getId() + "/followers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    private static String profilePayload(String username, String picture) {
        return "{\"username\":\"" + username + "\",\"name\":\"Test User\",\"bio\":\"\",\"profile\":\"" + picture + "\"}";
    }

    private static final class MultipartFileStub implements org.springframework.web.multipart.MultipartFile {
        private final long size;
        private MultipartFileStub(long size) { this.size = size; }
        public String getName() { return "video"; }
        public String getOriginalFilename() { return "oversized.mp4"; }
        public String getContentType() { return "video/mp4"; }
        public boolean isEmpty() { return false; }
        public long getSize() { return size; }
        public byte[] getBytes() { throw new UnsupportedOperationException(); }
        public java.io.InputStream getInputStream() { throw new UnsupportedOperationException(); }
        public void transferTo(java.io.File destination) { throw new UnsupportedOperationException(); }
    }
}
