package com.homie.backend.security;

import com.homie.backend.entity.User;
import com.homie.backend.repository.UserRepository;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTests {
    private JwtService jwtService;
    private UserRepository userRepository;
    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        jwtService = mock(JwtService.class);
        userRepository = mock(UserRepository.class);
        filter = new JwtAuthenticationFilter(jwtService, userRepository);
        ReflectionTestUtils.setField(filter, "supportEmail", "support@example.test");
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validJwtFindsUserCaseInsensitivelyAndSetsSecurityContext() throws Exception {
        User user = user("Homie.User@Example.Test", 0, "ACTIVE");
        when(jwtService.extractEmail("test-token")).thenReturn("homie.user@example.test");
        when(jwtService.extractTokenVersion("test-token")).thenReturn(0);
        when(userRepository.findByEmailIgnoreCase("homie.user@example.test")).thenReturn(Optional.of(user));
        FilterChain chain = mock(FilterChain.class);
        MockHttpServletRequest request = requestWithToken();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(request, response, chain);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertEquals(user.getEmail(), authentication.getName());
        assertEquals(200, response.getStatus());
        verify(userRepository).findByEmailIgnoreCase("homie.user@example.test");
        verify(chain).doFilter(request, response);
    }

    @Test
    void missingUserReturnsExplicitUnauthorizedInsteadOfFallingThroughAnonymously() throws Exception {
        when(jwtService.extractEmail("test-token")).thenReturn("missing@example.test");
        when(jwtService.extractTokenVersion("test-token")).thenReturn(0);
        when(userRepository.findByEmailIgnoreCase("missing@example.test")).thenReturn(Optional.empty());
        FilterChain chain = mock(FilterChain.class);
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(requestWithToken(), response, chain);

        assertEquals(401, response.getStatus());
        assertEquals("{\"message\":\"Invalid or expired token\"}", response.getContentAsString());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain, never()).doFilter(any(), any());
    }

    @Test
    void invalidOrExpiredJwtIsRejectedWithoutLookingUpAUser() throws Exception {
        when(jwtService.extractEmail("test-token")).thenThrow(new IllegalArgumentException("invalid signature"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(requestWithToken(), response, mock(FilterChain.class));

        assertEquals(401, response.getStatus());
        verifyNoInteractions(userRepository);
    }

    @Test
    void tokenVersionMismatchIsRejected() throws Exception {
        User user = user("homie.user@example.test", 1, "ACTIVE");
        when(jwtService.extractEmail("test-token")).thenReturn(user.getEmail());
        when(jwtService.extractTokenVersion("test-token")).thenReturn(0);
        when(userRepository.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(requestWithToken(), response, mock(FilterChain.class));

        assertEquals(401, response.getStatus());
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void suspendedUserKeepsExistingSuspensionResponse() throws Exception {
        User user = user("homie.user@example.test", 0, "SUSPENDED");
        user.setSuspensionReason("test reason");
        when(jwtService.extractEmail("test-token")).thenReturn(user.getEmail());
        when(jwtService.extractTokenVersion("test-token")).thenReturn(0);
        when(userRepository.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilterInternal(requestWithToken(), response, mock(FilterChain.class));

        assertEquals(403, response.getStatus());
        assertTrue(response.getContentAsString().contains("ACCOUNT_SUSPENDED"));
        assertTrue(response.getContentAsString().contains("support@example.test"));
        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private MockHttpServletRequest requestWithToken() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/posts/feed");
        request.addHeader("Authorization", "Bearer test-token");
        return request;
    }

    private User user(String email, int tokenVersion, String status) {
        return User.builder()
                .id(22L)
                .username("homieuser")
                .email(email)
                .password("encoded-test-password")
                .tokenVersion(tokenVersion)
                .accountStatus(status)
                .build();
    }
}
