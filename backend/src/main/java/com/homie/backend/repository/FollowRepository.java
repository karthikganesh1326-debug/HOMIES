package com.homie.backend.repository;

import com.homie.backend.entity.Follow;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.repository.query.Param;

public interface FollowRepository extends JpaRepository<Follow, Long> {

    Optional<Follow> findByFollower_IdAndFollowing_Id(
            Long followerId, Long followingId);

    List<Follow> findByFollower_Id(Long followerId);

    @org.springframework.data.jpa.repository.Query("select f.following.id from Follow f where f.follower.id = :followerId and f.status = 'ACCEPTED'")
    List<Long> findFollowingIdsByFollowerId(@Param("followerId") Long followerId);

    List<Follow> findByFollowing_Id(Long followingId);

    Optional<Follow> findByFollower_IdAndFollowing_IdAndStatus(Long followerId, Long followingId, String status);
    List<Follow> findByFollower_IdAndStatus(Long followerId, String status);
    List<Follow> findByFollowing_IdAndStatus(Long followingId, String status);
    void deleteAllByFollower_Id(Long followerId);
    void deleteAllByFollowing_Id(Long followingId);

    @org.springframework.data.jpa.repository.Query("select f.following.id from Follow f where f.follower.id = :followerId and f.status = 'ACCEPTED'")
    List<Long> findAcceptedFollowingIdsByFollowerId(@Param("followerId") Long followerId);

    @org.springframework.data.jpa.repository.Query("select f.follower.id from Follow f where f.following.id = :followingId and f.status = 'ACCEPTED'")
    List<Long> findAcceptedFollowerIdsByFollowingId(@Param("followingId") Long followingId);
}
