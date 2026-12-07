package com.homie.backend.repository;
import com.homie.backend.entity.Reel;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
public interface ReelRepository extends JpaRepository<Reel, Long> {
    List<Reel> findAllByOrderByCreatedAtDesc();
    Page<Reel> findAllByOrderByCreatedAtDesc(Pageable pageable);
    Page<Reel> findByUser_UsernameContainingIgnoreCaseOrderByCreatedAtDesc(String username, Pageable pageable);
    void deleteAllByUser_Id(Long userId);
}
