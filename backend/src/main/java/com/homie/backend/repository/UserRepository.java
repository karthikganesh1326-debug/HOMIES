package com.homie.backend.repository;
import com.homie.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByUsername(String username);

    Optional<User> findByUsernameIgnoreCase(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUsernameIgnoreCase(String username);

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByGoogleSubject(String googleSubject);

    Page<User> findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(String username, String email, Pageable pageable);
    Page<User> findByAccountStatus(String accountStatus, Pageable pageable);
    Page<User> findByAccountStatusAndUsernameContainingIgnoreCaseOrAccountStatusAndEmailContainingIgnoreCase(String status1, String username, String status2, String email, Pageable pageable);
    long countByAccountStatus(String accountStatus);

    @Query(value = "select u from User u where u.id <> :currentUserId and u.id not in (select f.following.id from Follow f where f.follower.id = :currentUserId) order by u.id desc",
            countQuery = "select count(u) from User u where u.id <> :currentUserId and u.id not in (select f.following.id from Follow f where f.follower.id = :currentUserId)")
    Page<User> findSuggestions(@Param("currentUserId") Long currentUserId, Pageable pageable);
}
