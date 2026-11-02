package com.fitset.domain.social.follow;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FollowRepository extends JpaRepository<Follow, UUID> {

    @Query("""
            select f from Follow f
            where f.followeeId = :userId and f.followerId not in :unreachableUserIds
            order by f.createdAt desc, f.id desc""")
    Slice<Follow> findFollowerPage(
            @Param("userId") UUID userId,
            @Param("unreachableUserIds") Collection<UUID> unreachableUserIds,
            Pageable pageable);

    @Query("""
            select f from Follow f
            where f.followerId = :userId and f.followeeId not in :unreachableUserIds
            order by f.createdAt desc, f.id desc""")
    Slice<Follow> findFollowingPage(
            @Param("userId") UUID userId,
            @Param("unreachableUserIds") Collection<UUID> unreachableUserIds,
            Pageable pageable);

    @Query("""
            select p.userId from UserProfile p
            left join Follow f on f.followeeId = p.userId
            where p.userId not in :excludedUserIds
            group by p.userId
            order by count(f) desc, p.userId asc""")
    Slice<UUID> findRecommendedUserIds(
            @Param("excludedUserIds") Collection<UUID> excludedUserIds,
            Pageable pageable
    );

    @Query("""
            select new com.fitset.domain.social.follow.FollowerCount(f.followeeId, count(f))
            from Follow f
            where f.followeeId in :userIds
            group by f.followeeId""")
    FollowerCounts countFollowersByUserIdIn(@Param("userIds") Collection<UUID> userIds);

    @Query("select f.followeeId from Follow f where f.followerId = :followerId and f.followeeId in :userIds")
    List<UUID> findFolloweeIdsFollowedBy(
            @Param("followerId") UUID followerId,
            @Param("userIds") Collection<UUID> userIds
    );

    @Query("select f.followeeId from Follow f where f.followerId = :followerId")
    List<UUID> findFolloweeIdsByFollowerId(@Param("followerId") UUID followerId);

    @Query("select f.followerId from Follow f where f.followeeId = :followeeId")
    List<UUID> findFollowerIdsByFolloweeId(@Param("followeeId") UUID followeeId);

    long countByFolloweeId(UUID followeeId);

    long countByFollowerId(UUID followerId);

    boolean existsByFollowerIdAndFolloweeId(UUID followerId, UUID followeeId);

    void deleteByFollowerIdAndFolloweeId(UUID followerId, UUID followeeId);

    @Modifying
    @Query("delete from Follow f where f.followerId = :userId or f.followeeId = :userId")
    void deleteAllInvolvingUser(@Param("userId") UUID userId);
}
