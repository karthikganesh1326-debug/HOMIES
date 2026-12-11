package com.homie.backend.repository;

import com.homie.backend.entity.Post;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long> {
    List<Post> findAllByOrderByCreatedAtDesc();
    List<Post> findAllByUser_IdOrderByCreatedAtDesc(Long userId);
    Page<Post> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<Post> findByUser_UsernameContainingIgnoreCaseOrderByCreatedAtDesc(String username, Pageable pageable);
    void deleteAllByUser_Id(Long userId);
}
