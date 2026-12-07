package com.homie.backend.repository;

import com.homie.backend.entity.PostComment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PostCommentRepository extends JpaRepository<PostComment, Long> {
    List<PostComment> findAllByPost_IdOrderByCreatedAtAsc(Long postId);
    long countByPost_Id(Long postId);
    void deleteAllByPost_Id(Long postId);
    void deleteAllByPost_User_Id(Long userId);
    void deleteAllByUser_Id(Long userId);
}
