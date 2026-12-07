package com.homie.backend.repository;

import com.homie.backend.entity.HomiePayment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface HomiePaymentRepository extends JpaRepository<HomiePayment, Long> {
    Optional<HomiePayment> findByRazorpayOrderId(String orderId);
    Optional<HomiePayment> findByRazorpayOrderIdAndUser_Email(String orderId, String email);
    boolean existsByRazorpayPaymentId(String paymentId);
    void deleteAllByUser_Id(Long userId);
}
