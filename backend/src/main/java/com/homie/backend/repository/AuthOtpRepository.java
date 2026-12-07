package com.homie.backend.repository;

import com.homie.backend.entity.AuthOtp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;
import java.time.Instant;

public interface AuthOtpRepository extends JpaRepository<AuthOtp, Long> {
    Optional<AuthOtp> findByEmailAndPurpose(String email, AuthOtp.Purpose purpose);
    void deleteAllByEmail(String email);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query("update AuthOtp o set o.consumed = true where o.id = :id and o.consumed = false and o.expiresAt > :now")
    int consumeIfActive(@Param("id") Long id, @Param("now") Instant now);

    @Modifying
    @Transactional
    @Query("delete from AuthOtp o where o.expiresAt < :cutoff")
    int deleteExpiredBefore(@Param("cutoff") Instant cutoff);
}
