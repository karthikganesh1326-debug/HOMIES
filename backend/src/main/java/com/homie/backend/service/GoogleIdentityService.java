package com.homie.backend.service;

import com.google.api.client.googleapis.auth.oauth2.GoogleIdToken;
import com.google.api.client.googleapis.auth.oauth2.GoogleIdTokenVerifier;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

@Service
@RequiredArgsConstructor
public class GoogleIdentityService {
    private static final Logger LOGGER = LoggerFactory.getLogger(GoogleIdentityService.class);
    @Value("${homie.google.client-id:}") private String clientId;

    public GoogleIdentity verify(String token) {
        if (clientId == null || clientId.isBlank()) {
            LOGGER.warn("Google sign-in rejected because GOOGLE_CLIENT_ID is not set in the backend process");
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Google sign-in is not configured on the server. Set GOOGLE_CLIENT_ID to the same Web Client ID used by Vite, then restart the backend.");
        }
        try {
            GoogleIdTokenVerifier verifier = new GoogleIdTokenVerifier.Builder(new NetHttpTransport(), GsonFactory.getDefaultInstance())
                    .setAudience(List.of(clientId)).build();
            GoogleIdToken idToken = verifier.verify(token);
            if (idToken == null) throw new IllegalArgumentException("Invalid token");
            GoogleIdToken.Payload payload = idToken.getPayload();
            if (!Boolean.TRUE.equals(payload.getEmailVerified()) || payload.getSubject() == null || payload.getEmail() == null) {
                throw new IllegalArgumentException("Unverified account");
            }
            return new GoogleIdentity(payload.getSubject(), payload.getEmail(), (String) payload.get("name"));
        } catch (Exception exception) {
            LOGGER.warn("Google ID-token verification failed ({})", exception.getClass().getSimpleName());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Google sign-in could not verify this account");
        }
    }

    public record GoogleIdentity(String subject, String email, String name) { }
}
