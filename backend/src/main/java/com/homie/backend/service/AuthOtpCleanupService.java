package com.homie.backend.service;

import com.homie.backend.repository.AuthOtpRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import java.time.Instant;
import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AuthOtpCleanupService {
    private final AuthOtpRepository repository;

    // Keep recent rows long enough to retain the hourly issuance throttle window.
    @Scheduled(cron = "0 17 * * * *")
    public void removeExpiredOtpRecords() {
        repository.deleteExpiredBefore(Instant.now().minus(Duration.ofDays(2)));
    }
}
