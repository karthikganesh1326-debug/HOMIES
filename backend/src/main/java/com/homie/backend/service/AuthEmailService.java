package com.homie.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
@RequiredArgsConstructor
public class AuthEmailService {
    private static final Logger LOGGER = LoggerFactory.getLogger(AuthEmailService.class);
    private final JavaMailSender mailSender;
    @Value("${homie.mail.from:${spring.mail.username:}}") private String from;

    public void sendRegistrationCode(String email, String code) {
        send(email, "Verify your HOMIE account", "Your HOMIE verification code is " + code + ". It expires in 5 minutes. Never share this code.");
    }

    public void sendPasswordResetCode(String email, String code) {
        send(email, "Reset your HOMIE password", "Your HOMIE password reset code is " + code + ". It expires in 5 minutes. Never share this code.");
    }

    public void sendAccountDeletionCode(String email, String code) {
        send(email, "Confirm HOMIE account deletion", "Your HOMIE account deletion code is " + code + ". It expires in 5 minutes. Never share this code.");
    }

    private void send(String recipient, String subject, String body) {
        SimpleMailMessage message = new SimpleMailMessage();
        if (from != null && !from.isBlank()) message.setFrom(from);
        message.setTo(recipient);
        message.setSubject(subject);
        message.setText("HOMIE\n\n" + body + "\n\nIf you did not request this, you can ignore this email.");
        try {
            mailSender.send(message);
            LOGGER.info("HOMIE OTP email delivered through configured SMTP");
        } catch (MailException exception) {
            Throwable rootCause = exception;
            while (rootCause.getCause() != null && rootCause.getCause() != rootCause) {
                rootCause = rootCause.getCause();
            }
            LOGGER.error("HOMIE OTP email delivery failed ({}; root cause {})",
                    exception.getClass().getSimpleName(), rootCause.getClass().getSimpleName());
            throw exception;
        }
    }
}
