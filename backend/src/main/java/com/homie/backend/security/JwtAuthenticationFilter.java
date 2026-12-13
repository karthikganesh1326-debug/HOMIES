package com.homie.backend.security;

import com.homie.backend.entity.User;
import com.homie.backend.repository.UserRepository;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService jwtService;
    private final UserRepository userRepository;
    @Value("${homie.support.email:}")
    private String supportEmail;

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            LOGGER.info("JWT auth diagnostic method={} path={} authorizationPresent={} category=missing_bearer_header",
                    request.getMethod(), diagnosticRoute(request), authHeader != null);
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        final String email;
        final int tokenVersion;
        try {
            String subject = jwtService.extractEmail(token);
            if (subject == null || subject.isBlank()) {
                throw new IllegalArgumentException("JWT subject is missing");
            }
            email = subject.trim();
            tokenVersion = jwtService.extractTokenVersion(token);
            LOGGER.info("JWT auth diagnostic method={} path={} tokenValidation=success subjectExtraction=success",
                    request.getMethod(), diagnosticRoute(request));
        } catch (Exception exception) {
            LOGGER.warn("JWT auth diagnostic method={} path={} tokenValidation=failure category=jwt_validation_failed exceptionType={}",
                    request.getMethod(), diagnosticRoute(request), exception.getClass().getSimpleName());
            SecurityContextHolder.clearContext();
            writeUnauthorized(response, "Invalid or expired token");
            return;
        }

        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            // Keep database failures outside the JWT parsing catch. A transient
            // repository error must not be converted into a 401 that signs the
            // user out in the frontend.
            User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
            if (user == null) {
                LOGGER.warn("JWT auth diagnostic method={} path={} userLookup=failure category=subject_user_not_found",
                        request.getMethod(), diagnosticRoute(request));
                SecurityContextHolder.clearContext();
                writeUnauthorized(response, "Invalid or expired token");
                return;
            }

            if ("SUSPENDED".equals(user.getAccountStatus())) {
                LOGGER.warn("JWT auth diagnostic method={} path={} userLookup=success securityContextPopulated=false category=account_suspended",
                        request.getMethod(), diagnosticRoute(request));
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.getWriter().write("{\"code\":\"ACCOUNT_SUSPENDED\",\"message\":\"Your HOMIE account has been suspended\",\"reason\":" +
                        json(user.getSuspensionReason() == null ? "" : user.getSuspensionReason()) +
                        ",\"supportEmail\":" + json(supportEmail) + "}");
                return;
            }

            if (user.getTokenVersion() != tokenVersion) {
                LOGGER.warn("JWT auth diagnostic method={} path={} userLookup=success securityContextPopulated=false category=token_version_mismatch",
                        request.getMethod(), diagnosticRoute(request));
                SecurityContextHolder.clearContext();
                writeUnauthorized(response, "Invalid or expired token");
                return;
            }

            UserDetails userDetails = org.springframework.security.core.userdetails.User
                    .withUsername(user.getEmail())
                    .password(user.getPassword())
                    .authorities("ROLE_" + (user.getRole() == null ? "USER" : user.getRole()))
                    .build();

            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    userDetails, null, userDetails.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        LOGGER.info("JWT auth diagnostic method={} path={} userLookup=success securityContextPopulated={}",
                request.getMethod(), diagnosticRoute(request),
                SecurityContextHolder.getContext().getAuthentication() != null);

        filterChain.doFilter(request, response);
    }

    private String diagnosticRoute(HttpServletRequest request) {
        String path = request.getRequestURI();
        if ("/api/media/signature".equals(path)) return "/api/media/signature";
        if (path.matches("/api/reels/user/\\d+")) return "/api/reels/user/{userId}";
        if ("/api/reels".equals(path)) return "/api/reels";
        if ("/api/posts".equals(path)) return "/api/posts";
        if ("/api/users/profile".equals(path)) return "/api/users/profile";
        if (path.startsWith("/api/follows/")) return "/api/follows/{route}";
        if (path.startsWith("/api/users/")) return "/api/users/{route}";
        if (path.startsWith("/api/posts/")) return "/api/posts/{route}";
        if (path.startsWith("/api/reels/")) return "/api/reels/{route}";
        return path.startsWith("/api/") ? "/api/{route}" : "/{route}";
    }
    private void writeUnauthorized(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }

    private String json(String value) {
        StringBuilder result = new StringBuilder("\"");
        for (char c : value.toCharArray()) {
            switch (c) {
                case '"' -> result.append("\\\"");
                case '\\' -> result.append("\\\\");
                case '\n' -> result.append("\\n");
                case '\r' -> result.append("\\r");
                case '\t' -> result.append("\\t");
                default -> { if (c < 0x20) result.append(String.format("\\u%04x", (int)c)); else result.append(c); }
            }
        }
        return result.append('"').toString();
    }
}
