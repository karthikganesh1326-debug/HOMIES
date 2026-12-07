package com.homie.backend.service;

import com.homie.backend.dto.PaymentDtos;
import com.homie.backend.entity.HomiePayment;
import com.homie.backend.entity.User;
import com.homie.backend.repository.HomiePaymentRepository;
import com.homie.backend.repository.UserRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.Payment;
import lombok.RequiredArgsConstructor;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

@Service
@RequiredArgsConstructor
public class PaymentService {
    private static final int AMOUNT_PAISE = 1000;
    private final UserRepository userRepository;
    private final HomiePaymentRepository paymentRepository;

    @Value("${razorpay.key-id:}") private String keyId;
    @Value("${razorpay.key-secret:}") private String keySecret;
    @Value("${razorpay.webhook-secret:}") private String webhookSecret;

    @Transactional
    public PaymentDtos.OrderResponse createOrder(String email) {
        User user = getUser(email);
        if (user.isVerified()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Account is already verified");
        try {
            JSONObject orderRequest = new JSONObject();
            orderRequest.put("amount", AMOUNT_PAISE);
            orderRequest.put("currency", "INR");
            orderRequest.put("receipt", "homie-user-" + user.getId() + "-" + System.nanoTime());
            orderRequest.put("notes", new JSONObject().put("user_id", user.getId().toString()).put("purpose", "blue_tick"));
            Order order = razorpay().orders.create(orderRequest);
            HomiePayment payment = new HomiePayment();
            payment.setUser(user);
            payment.setRazorpayOrderId(order.get("id"));
            payment.setAmount(AMOUNT_PAISE);
            payment.setCurrency("INR");
            payment.setStatus("CREATED");
            paymentRepository.save(payment);
            return new PaymentDtos.OrderResponse(order.get("id"), AMOUNT_PAISE, "INR", requireTestKeyId());
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not create a Razorpay order");
        }
    }

    @Transactional
    public PaymentDtos.VerifyResponse verify(String email, PaymentDtos.VerifyRequest request) {
        HomiePayment record = paymentRepository.findByRazorpayOrderIdAndUser_Email(request.razorpayOrderId(), email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Payment order not found"));
        if (record.getStatus().equals("CAPTURED")) return new PaymentDtos.VerifyResponse(true, "Account verified");
        if (!constantTimeEquals(hmac(request.razorpayOrderId() + "|" + request.razorpayPaymentId(), requireValue(keySecret, "Razorpay key secret")), request.razorpaySignature())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid payment signature");
        }
        try {
            Payment gatewayPayment = razorpay().payments.fetch(request.razorpayPaymentId());
            String fetchedOrderId = gatewayPayment.get("order_id");
            String status = gatewayPayment.get("status");
            int amount = ((Number) gatewayPayment.get("amount")).intValue();
            if (!request.razorpayOrderId().equals(fetchedOrderId) || amount != AMOUNT_PAISE || !"captured".equals(status)) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment is not captured for this order");
            }
            activate(record, request.razorpayPaymentId());
            return new PaymentDtos.VerifyResponse(true, "Account verified");
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Could not confirm payment with Razorpay");
        }
    }

    @Transactional(readOnly = true)
    public PaymentDtos.VerificationStatus status(String email) {
        User user = getUser(email);
        return new PaymentDtos.VerificationStatus(user.isVerified(), user.getVerifiedAt());
    }

    @Transactional
    public void handleWebhook(String rawBody, String signature) {
        requireValue(webhookSecret, "Razorpay webhook secret");
        if (!constantTimeEquals(hmac(rawBody, webhookSecret), signature)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook signature");
        }
        try {
            JSONObject event = new JSONObject(rawBody);
            String eventName = event.optString("event");
            JSONObject entity = event.optJSONObject("payload") == null ? null
                    : event.getJSONObject("payload").optJSONObject("payment") == null ? null
                    : event.getJSONObject("payload").getJSONObject("payment").optJSONObject("entity");
            if (entity == null) return;
            String orderId = entity.optString("order_id", "");
            HomiePayment record = paymentRepository.findByRazorpayOrderId(orderId).orElse(null);
            if (record == null || !record.getCurrency().equals(entity.optString("currency", ""))
                    || entity.optInt("amount", -1) != AMOUNT_PAISE) return;
            if ("payment.captured".equals(eventName) && "captured".equals(entity.optString("status"))) {
                activate(record, entity.getString("id"));
            } else if ("payment.failed".equals(eventName) && !"CAPTURED".equals(record.getStatus())) {
                record.setStatus("FAILED");
            }
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid webhook payload");
        }
    }

    private void activate(HomiePayment record, String paymentId) {
        if (record.getRazorpayPaymentId() != null && !record.getRazorpayPaymentId().equals(paymentId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Order is already linked to another payment");
        }
        if (paymentRepository.existsByRazorpayPaymentId(paymentId) && !paymentId.equals(record.getRazorpayPaymentId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment was already processed");
        }
        record.setRazorpayPaymentId(paymentId);
        record.setStatus("CAPTURED");
        User user = record.getUser();
        if (!user.isVerified()) {
            user.setVerified(true);
            user.setVerifiedAt(Instant.now());
            userRepository.save(user);
        }
        paymentRepository.save(record);
    }

    private User getUser(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private RazorpayClient razorpay() throws Exception {
        return new RazorpayClient(requireTestKeyId(), requireValue(keySecret, "Razorpay key secret"));
    }

    private String requireTestKeyId() {
        String configuredKey = requireValue(keyId, "Razorpay key ID");
        if (!configuredKey.startsWith("rzp_test_")) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Only Razorpay test keys are enabled for this integration");
        }
        return configuredKey;
    }

    private static String requireValue(String value, String label) {
        if (value == null || value.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, label + " is not configured");
        return value;
    }

    private static String hmac(String payload, String secret) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Could not calculate payment signature");
        }
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        return actual != null && MessageDigest.isEqual(expected.getBytes(StandardCharsets.US_ASCII), actual.getBytes(StandardCharsets.US_ASCII));
    }
}
