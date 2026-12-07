package com.homie.backend.repository;
import com.homie.backend.entity.Story;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
public interface StoryRepository extends JpaRepository<Story, Long> {
    List<Story> findAllByOrderByCreatedAtAsc();
    List<Story> findAllByUser_IdInOrderByCreatedAtAsc(java.util.Collection<Long> userIds);
    List<Story> findAllByUser_IdInAndCreatedAtAfterOrderByCreatedAtAsc(java.util.Collection<Long> userIds, java.time.Instant createdAt);
    Page<Story> findAllByCreatedAtAfterOrderByCreatedAtDesc(java.time.Instant createdAt, Pageable pageable);
    Page<Story> findByCreatedAtAfterAndUser_UsernameContainingIgnoreCaseOrderByCreatedAtDesc(java.time.Instant createdAt, String username, Pageable pageable);
    void deleteAllByUser_Id(Long userId);
}
