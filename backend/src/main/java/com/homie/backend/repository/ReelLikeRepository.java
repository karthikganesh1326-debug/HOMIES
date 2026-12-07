package com.homie.backend.repository;
import com.homie.backend.entity.ReelLike;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
public interface ReelLikeRepository extends JpaRepository<ReelLike, Long> {
    Optional<ReelLike> findByReel_IdAndUser_Id(Long reelId, Long userId);
    long countByReel_Id(Long reelId);
    boolean existsByReel_IdAndUser_Id(Long reelId, Long userId);
    void deleteAllByReel_Id(Long reelId);
    void deleteAllByReel_User_Id(Long userId);
    void deleteAllByUser_Id(Long userId);
}
