package com.homie.backend.service;

import com.homie.backend.dto.*;
import com.homie.backend.entity.AuthOtp;
import com.homie.backend.entity.User;
import com.homie.backend.exception.AccountSuspendedException;
import com.homie.backend.repository.AuthOtpRepository;
import com.homie.backend.repository.UserRepository;
import com.homie.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class AuthService {
    private static final Duration OTP_LIFETIME = Duration.ofMinutes(5);
    private static final Duration ISSUE_WINDOW = Duration.ofHours(1);
    private static final Duration RESEND_DELAY = Duration.ofSeconds(45);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String[] DEFAULT_PROFILE_PICTURES = {
            "/assets/default1.jpeg",
            "/assets/default2.jpeg",
            "/assets/default3.jpeg"
    };

    private final UserRepository userRepository;
    private final AuthOtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuthEmailService emailService;
    private final GoogleIdentityService googleIdentityService;
    @Value("${homie.support.email:}")
    private String supportEmail;

    public MessageResponse requestRegistrationOtp(RegisterRequest request) {
        String email = normalizeEmail(request.getEmail());
        String username = request.getUsername().trim();
        assertRegistrationAvailable(email, username);
        issueCode(email, AuthOtp.Purpose.REGISTRATION, username,
                passwordEncoder.encode(request.getPassword()), true);
        return new MessageResponse("Verification code sent if delivery is available", RESEND_DELAY.toSecondsPart(), null);
    }

    public AuthResponse verifyRegistrationOtp(OtpRequest request) {
        String email = normalizeEmail(request.getEmail());
        AuthOtp otp = requireOtp(email, AuthOtp.Purpose.REGISTRATION);
        verifyCode(otp, request.getOtp());
        if (otpRepository.consumeIfActive(otp.getId(), Instant.now()) != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code");
        }
        assertRegistrationAvailable(email, otp.getPendingUsername());
        User user = User.builder().username(otp.getPendingUsername()).email(email)
                .password(otp.getPendingPasswordHash()).profile(randomDefaultProfilePicture())
                .emailVerified(true).emailVerifiedAt(Instant.now()).build();
        userRepository.saveAndFlush(user);
        return response("Registration successful", user);
    }

    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.getEmail());
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        if (user.getPassword() == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        if ("SUSPENDED".equals(user.getAccountStatus())) {
            throw new AccountSuspendedException(supportEmail);
        }
        return response("Login successful", user);
    }

    public MessageResponse requestAccountDeletionOtp(String authenticatedEmail) {
        User user = userRepository.findByEmailIgnoreCase(normalizeEmail(authenticatedEmail))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        String email = normalizeEmail(user.getEmail());
        issueCode(email, AuthOtp.Purpose.ACCOUNT_DELETION, null, null, true);
        return new MessageResponse("A deletion verification code was sent to your account email.", RESEND_DELAY.toSecondsPart(), null);
    }

    public void consumeAccountDeletionOtp(String authenticatedEmail, String code) {
        String email = normalizeEmail(authenticatedEmail);
        userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        AuthOtp otp = requireOtp(email, AuthOtp.Purpose.ACCOUNT_DELETION);
        verifyCode(otp, code);
        if (otpRepository.consumeIfActive(otp.getId(), Instant.now()) != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code");
        }
    }

    public MessageResponse requestPasswordReset(String rawEmail) {
        String email = normalizeEmail(rawEmail);
        User user = userRepository.findByEmailIgnoreCase(email).orElse(null);
        issueCode(email, AuthOtp.Purpose.PASSWORD_RESET, null, null, user != null && user.getPassword() != null);
        return new MessageResponse("If an account exists for this email, a verification code has been sent.", 45, null);
    }

    public MessageResponse verifyPasswordResetOtp(OtpRequest request) {
        String email = normalizeEmail(request.getEmail());
        AuthOtp otp = requireOtp(email, AuthOtp.Purpose.PASSWORD_RESET);
        verifyCode(otp, request.getOtp());
        if (otpRepository.consumeIfActive(otp.getId(), Instant.now()) != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code");
        }
        String resetToken = randomToken();
        AuthOtp authorization = AuthOtp.builder().email(email).purpose(AuthOtp.Purpose.RESET_AUTHORIZATION)
                .secretHash(passwordEncoder.encode(resetToken)).createdAt(Instant.now())
                .windowStartedAt(Instant.now()).windowIssueCount(1)
                .expiresAt(Instant.now().plus(Duration.ofMinutes(10))).attempts(0).consumed(false).build();
        otpRepository.save(authorization);
        return new MessageResponse("Code verified", null, resetToken);
    }

    public MessageResponse resetPassword(PasswordResetRequest request) {
        AuthOtp authorization = requireOtp(normalizeEmail(request.getEmail()), AuthOtp.Purpose.RESET_AUTHORIZATION);
        if (!passwordEncoder.matches(request.getResetToken(), authorization.getSecretHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Password reset verification has expired. Request a new code.");
        }
        if (otpRepository.consumeIfActive(authorization.getId(), Instant.now()) != 1) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Password reset verification has expired. Request a new code.");
        }
        User user = userRepository.findByEmailIgnoreCase(authorization.getEmail())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to reset password"));
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setTokenVersion(user.getTokenVersion() + 1);
        userRepository.save(user);
        return new MessageResponse("Password reset successfully", null, null);
    }

    public AuthResponse authenticateGoogle(String idToken) {
        GoogleIdentityService.GoogleIdentity identity = googleIdentityService.verify(idToken);
        String email = normalizeEmail(identity.email());
        User user = userRepository.findByGoogleSubject(identity.subject()).orElse(null);
        if (user == null) {
            user = userRepository.findByEmailIgnoreCase(email).orElse(null);
            if (user != null) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "An account already uses this email. Log in with your password first; accounts are not linked automatically.");
            }
            String username = uniqueUsername(identity.name(), email);
            user = User.builder().username(username).email(email)
                    .password(passwordEncoder.encode(randomToken())).googleSubject(identity.subject())
                    .profile(randomDefaultProfilePicture()).emailVerified(true).emailVerifiedAt(Instant.now())
                    .name(identity.name()).build();
            userRepository.saveAndFlush(user);
        } else if (!user.getEmail().equalsIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Google account identity does not match");
        }
        if ("SUSPENDED".equals(user.getAccountStatus())) throw new AccountSuspendedException(supportEmail);
        return response("Google sign-in successful", user);
    }

    private void issueCode(String email, AuthOtp.Purpose purpose, String username, String passwordHash, boolean sendEmail) {
        Instant now = Instant.now();
        if (purpose == AuthOtp.Purpose.PASSWORD_RESET) {
            otpRepository.findByEmailAndPurpose(email, AuthOtp.Purpose.RESET_AUTHORIZATION).ifPresent(auth -> {
                auth.setConsumed(true);
                otpRepository.save(auth);
            });
        }
        AuthOtp record = otpRepository.findByEmailAndPurpose(email, purpose).orElse(null);
        if (record != null && !record.isConsumed() && record.getCreatedAt().plus(RESEND_DELAY).isAfter(now)) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Please wait before requesting another code");
        }
        if (record == null) {
            record = AuthOtp.builder().email(email).purpose(purpose).windowStartedAt(now).windowIssueCount(0).build();
        } else if (record.getWindowStartedAt().plus(ISSUE_WINDOW).isBefore(now)) {
            record.setWindowStartedAt(now);
            record.setWindowIssueCount(0);
        }
        if (record.getWindowIssueCount() >= 5) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many code requests. Try again later.");
        }
        String code = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(1_000_000));
        record.setSecretHash(passwordEncoder.encode(code));
        record.setPendingUsername(username);
        record.setPendingPasswordHash(passwordHash);
        record.setCreatedAt(now);
        record.setExpiresAt(now.plus(OTP_LIFETIME));
        record.setWindowIssueCount(record.getWindowIssueCount() + 1);
        record.setAttempts(0);
        record.setConsumed(false);
        otpRepository.saveAndFlush(record);
        if (sendEmail) {
            try {
                if (purpose == AuthOtp.Purpose.REGISTRATION) emailService.sendRegistrationCode(email, code);
                else if (purpose == AuthOtp.Purpose.ACCOUNT_DELETION) emailService.sendAccountDeletionCode(email, code);
                else emailService.sendPasswordResetCode(email, code);
            } catch (RuntimeException exception) {
                record.setConsumed(true);
                otpRepository.save(record);
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Unable to send email right now. Please try again later.");
            }
        }
    }

    private AuthOtp requireOtp(String email, AuthOtp.Purpose purpose) {
        AuthOtp otp = otpRepository.findByEmailAndPurpose(email, purpose)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code"));
        if (otp.isConsumed() || otp.getExpiresAt() == null || otp.getExpiresAt().isBefore(Instant.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code");
        }
        return otp;
    }

    private void verifyCode(AuthOtp otp, String code) {
        if (otp.getAttempts() >= 5) throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many incorrect attempts. Request a new code.");
        if (code == null || !passwordEncoder.matches(code, otp.getSecretHash())) {
            otp.setAttempts(otp.getAttempts() + 1);
            otpRepository.saveAndFlush(otp);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired verification code");
        }
    }

    private void assertRegistrationAvailable(String email, String username) {
        if (userRepository.existsByEmailIgnoreCase(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        if (userRepository.existsByUsernameIgnoreCase(username)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Username already taken");
    }

    private AuthResponse response(String message, User user) {
        return new AuthResponse(message, jwtService.generateToken(user), user.getUsername(), user.getEmail());
    }

    private String uniqueUsername(String name, String email) {
        String source = name == null || name.isBlank() ? email.substring(0, email.indexOf('@')) : name;
        String base = source.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "");
        if (base.length() < 3) base = "homie";
        base = base.substring(0, Math.min(24, base.length()));
        String candidate = base;
        int suffix = 1;
        while (userRepository.existsByUsernameIgnoreCase(candidate)) {
            String extra = Integer.toString(suffix++);
            candidate = base.substring(0, Math.min(base.length(), 30 - extra.length())) + extra;
        }
        return candidate;
    }

    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
    private String randomToken() { byte[] bytes = new byte[32]; RANDOM.nextBytes(bytes); return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes); }
    private String randomDefaultProfilePicture() {
        return DEFAULT_PROFILE_PICTURES[RANDOM.nextInt(DEFAULT_PROFILE_PICTURES.length)];
    }
}
