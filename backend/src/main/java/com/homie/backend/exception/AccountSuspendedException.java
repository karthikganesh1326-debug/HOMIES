package com.homie.backend.exception;

public final class AccountSuspendedException extends RuntimeException {
    private final String supportEmail;

    public AccountSuspendedException(String supportEmail) {
        super("Your HOMIE account has been suspended.");
        this.supportEmail = supportEmail;
    }

    public String getSupportEmail() {
        return supportEmail;
    }
}
