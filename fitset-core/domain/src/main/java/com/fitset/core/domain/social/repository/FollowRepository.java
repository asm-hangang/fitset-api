package com.fitset.core.domain.social.repository;

import com.fitset.core.domain.social.Follow;
import com.fitset.core.domain.social.FollowerCount;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface FollowRepository extends Repository<Follow, UUID> {

    @Query("select f from Follow f where f.followeeId = :userId order by f.createdAt desc, f.id desc")
    Slice<Follow> findFollowerPage(@Param("userId") UUID userId, Pageable pageable);

    @Query("select f from Follow f where f.followerId = :userId order by f.createdAt desc, f.id desc")
    Slice<Follow> findFollowingPage(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
            select p.userId from UserProfile p
            left join Follow f on f.followeeId = p.userId
            where p.userId <> :userId
              and p.userId not in (select fo.followeeId from Follow fo where fo.followerId = :userId)
              and p.userId not in (select b.blockedId from Block b where b.blockerId = :userId)
              and p.userId not in (select b.blockerId from Block b where b.blockedId = :userId)
            group by p.userId
            order by count(f) desc, p.userId asc""")
    Slice<UUID> findRecommendedUserIds(@Param("userId") UUID userId, Pageable pageable);

    @Query("""
            select new com.fitset.core.domain.social.FollowerCount(f.followeeId, count(f))
            from Follow f
            where f.followeeId in :userIds
            group by f.followeeId""")
    List<FollowerCount> countFollowersByUserIdIn(@Param("userIds") Collection<UUID> userIds);

    @Query("select f.followeeId from Follow f where f.followerId = :followerId and f.followeeId in :userIds")
    List<UUID> findFolloweeIdsFollowedBy(
            @Param("followerId") UUID followerId,
            @Param("userIds") Collection<UUID> userIds
    );

    @Query("select f.followeeId from Follow f where f.followerId = :followerId")
    List<UUID> findFolloweeIdsByFollowerId(@Param("followerId") UUID followerId);

    long countByFolloweeId(UUID followeeId);

    long countByFollowerId(UUID followerId);

    boolean existsByFollowerIdAndFolloweeId(UUID followerId, UUID followeeId);

    Follow save(Follow follow);

    void deleteByFollowerIdAndFolloweeId(UUID followerId, UUID followeeId);

    @Modifying
    @Query("delete from Follow f where f.followerId = :userId or f.followeeId = :userId")
    void deleteAllInvolvingUser(@Param("userId") UUID userId);
}
