package com.homie.backend.dto;

import jakarta.validation.constraints.NotBlank;

public final class PaymentDtos {
    private PaymentDtos() { }

    public record OrderResponse(String orderId, int amount, String currency, String keyId) { }
    public record VerifyRequest(
            @NotBlank String razorpayOrderId,
            @NotBlank String razorpayPaymentId,
            @NotBlank String razorpaySignature) { }
    public record VerificationStatus(boolean verified, java.time.Instant verifiedAt) { }
    public record VerifyResponse(boolean verified, String message) { }
}
