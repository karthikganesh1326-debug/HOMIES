package com.homie.backend.repository;

import com.homie.backend.entity.PostLike;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PostLikeRepository extends JpaRepository<PostLike, Long> {
    Optional<PostLike> findByPost_IdAndUser_Id(Long postId, Long userId);
    long countByPost_Id(Long postId);
    boolean existsByPost_IdAndUser_Id(Long postId, Long userId);
    void deleteAllByPost_Id(Long postId);
    void deleteAllByPost_User_Id(Long userId);
    void deleteAllByUser_Id(Long userId);
}
