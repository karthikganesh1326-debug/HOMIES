package com.homie.backend;

import com.homie.backend.entity.User;
import com.homie.backend.entity.Post;
import com.homie.backend.repository.PostRepository;
import com.homie.backend.config.AdminSchemaMigration;
import com.homie.backend.repository.AdminActivityLogRepository;
import com.homie.backend.entity.AdminActivityLog;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.security.JwtService;
import com.homie.backend.service.AuthService;
import com.homie.backend.service.AdminBootstrap;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import jakarta.persistence.EntityManager;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class AdminSecurityTests {
    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private JwtService jwt;
    @Autowired private PasswordEncoder encoder;
    @Autowired private AuthService auth;
    @Autowired private AdminBootstrap adminBootstrap;
    @Autowired private PostRepository posts;
    @Autowired private AdminSchemaMigration schemaMigration;
    @Autowired private AdminActivityLogRepository activityLogs;
    @Autowired private EntityManager entityManager;

    @Test void adminRoleIsResolvedFromDatabaseAndSuspensionBlocksExistingJwt() throws Exception {
        String suffix=UUID.randomUUID().toString().replace("-","").substring(0,12);
        User administrator=save("admin_"+suffix,"admin_"+suffix+"@example.test","ADMIN");
        User member=save("member_"+suffix,"member_"+suffix+"@example.test","USER");
        String adminToken=jwt.generateToken(administrator), memberToken=jwt.generateToken(member);

        mvc.perform(post("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\""+administrator.getEmail()+"\",\"password\":\"TestPassword123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
        mvc.perform(post("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\""+administrator.getEmail()+"\",\"password\":\"incorrect-password\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(post("/api/admin/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\""+administrator.getEmail()+"\",\"password\":\"TestPassword123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
        assertTrue(encoder.matches("TestPassword123", users.findById(administrator.getId()).orElseThrow().getPassword()),
                "Repeated login must not modify the admin password hash");
        ReflectionTestUtils.setField(adminBootstrap, "adminEmail", administrator.getEmail());
        ReflectionTestUtils.setField(adminBootstrap, "initialPassword", "BootstrapPassword123");
        adminBootstrap.run(null);
        assertTrue(encoder.matches("TestPassword123", users.findById(administrator.getId()).orElseThrow().getPassword()),
                "Startup bootstrap must not replace an existing administrator password");

        User legacyBlank = save("legacy_"+suffix,"legacy_"+suffix+"@example.test","USER");
        legacyBlank.setAccountStatus(""); users.saveAndFlush(legacyBlank);
        User legacySuspended = save("legacy_suspended_"+suffix,"legacy_suspended_"+suffix+"@example.test","USER");
        legacySuspended.setAccountStatus(""); legacySuspended.setSuspensionReason("Verified legacy suspension");
        legacySuspended.setSuspendedAt(java.time.Instant.now()); legacySuspended.setSuspendedByAdminId(administrator.getId());
        legacySuspended.setSuspendedByAdminEmail(administrator.getEmail()); users.saveAndFlush(legacySuspended);
        AdminActivityLog legacyAudit = new AdminActivityLog(); legacyAudit.setAdminId(administrator.getId());
        legacyAudit.setAdminEmail(administrator.getEmail()); legacyAudit.setActionType("USER_SUSPENDED");
        legacyAudit.setTargetType("USER"); legacyAudit.setTargetId(legacySuspended.getId());
        legacyAudit.setTargetLabel(legacySuspended.getUsername()); legacyAudit.setReason("Verified legacy suspension");
        activityLogs.saveAndFlush(legacyAudit);
        schemaMigration.repairUnmarkedLegacyStatuses();
        entityManager.refresh(legacyBlank); entityManager.refresh(legacySuspended);
        assertEquals("ACTIVE", legacyBlank.getAccountStatus());
        assertEquals("", legacySuspended.getAccountStatus(), "Suspension evidence must prevent legacy activation");

        mvc.perform(get("/api/admin/dashboard").header("Authorization","Bearer "+memberToken))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/dashboard").header("Authorization","Bearer "+adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalUsers").exists());
        mvc.perform(get("/api/admin/dashboard").header("Authorization","Bearer "+adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalUsers").exists());

        Post reported = new Post(); reported.setUser(administrator); reported.setImage("data:image/png;base64,AA=="); reported.setCaption("review me");
        posts.saveAndFlush(reported);
        mvc.perform(post("/api/reports").header("Authorization","Bearer "+memberToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"targetType\":\"POST\",\"targetId\":"+reported.getId()+",\"reason\":\"SPAM\",\"details\":\"Test report\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PENDING"));
        mvc.perform(get("/api/admin/reports").header("Authorization","Bearer "+adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].reporterEmail").value(member.getEmail()));
        mvc.perform(delete("/api/admin/posts/"+reported.getId()).header("Authorization","Bearer "+adminToken)
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Confirmed spam\"}"))
                .andExpect(status().isOk());
        assertFalse(posts.existsById(reported.getId()));
        mvc.perform(get("/api/admin/activity").header("Authorization","Bearer "+adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].actionType").value("POST_REMOVED"));

        mvc.perform(post("/api/admin/users/"+member.getId()+"/suspend")
                .header("Authorization","Bearer "+adminToken).contentType(MediaType.APPLICATION_JSON)
                .content("{\"reason\":\"Repeated abusive conduct\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accountStatus").value("SUSPENDED"));
        mvc.perform(get("/api/users/me").header("Authorization","Bearer "+memberToken))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.code").value("ACCOUNT_SUSPENDED"))
                .andExpect(jsonPath("$.reason").value("Repeated abusive conduct"));
        var login = new com.homie.backend.dto.LoginRequest();
        login.setEmail(member.getEmail()); login.setPassword("TestPassword123");
        assertThrows(com.homie.backend.exception.AccountSuspendedException.class, () -> auth.login(login));
        mvc.perform(post("/api/admin/users/"+member.getId()+"/reactivate").header("Authorization","Bearer "+adminToken))
                .andExpect(status().isOk()).andExpect(jsonPath("$.accountStatus").value("ACTIVE"));
        assertEquals(member.getEmail(), auth.login(login).getEmail(), "Reactivated users must be able to log in again");
    }

    private User save(String username,String email,String role) {
        User u=User.builder().username(username).email(email).password(encoder.encode("TestPassword123")).role(role).build();
        return users.saveAndFlush(u);
    }
}
