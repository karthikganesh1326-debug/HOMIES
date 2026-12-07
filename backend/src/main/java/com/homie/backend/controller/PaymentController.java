package com.homie.backend.controller;

import com.homie.backend.dto.PaymentDtos;
import com.homie.backend.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService paymentService;

    @PostMapping("/payment/create-order")
    public PaymentDtos.OrderResponse createOrder(Authentication authentication) {
        return paymentService.createOrder(authentication.getName());
    }

    @PostMapping("/payment/verify")
    public PaymentDtos.VerifyResponse verify(@Valid @RequestBody PaymentDtos.VerifyRequest request, Authentication authentication) {
        return paymentService.verify(authentication.getName(), request);
    }

    @GetMapping("/user/verification-status")
    public PaymentDtos.VerificationStatus verificationStatus(Authentication authentication) {
        return paymentService.status(authentication.getName());
    }

    @PostMapping(value = "/payment/webhook", consumes = MediaType.APPLICATION_JSON_VALUE)
    public void webhook(HttpServletRequest request, @RequestHeader(value = "X-Razorpay-Signature", required = false) String signature) throws IOException {
        String rawBody = new String(request.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        paymentService.handleWebhook(rawBody, signature);
    }
}
