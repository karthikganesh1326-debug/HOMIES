package com.homie.backend.repository;

import com.homie.backend.entity.PostSave;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PostSaveRepository extends JpaRepository<PostSave, Long> {
    Optional<PostSave> findByPost_IdAndUser_Id(Long postId, Long userId);
    boolean existsByPost_IdAndUser_Id(Long postId, Long userId);
    void deleteAllByPost_Id(Long postId);
    void deleteAllByPost_User_Id(Long userId);
    void deleteAllByUser_Id(Long userId);
}
