package com.homie.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AccountDeletionWorkflowService {
    private final AuthService authService;
    private final AccountDataDeletionService accountDataDeletionService;

    @Transactional
    public void deleteOwnAccount(String authenticatedEmail, String otp) {
        authService.consumeAccountDeletionOtp(authenticatedEmail, otp);
        accountDataDeletionService.deleteOwnAccount(authenticatedEmail);
    }
}
