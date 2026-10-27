package com.fitset.core.domain.social.repository;

import com.fitset.core.domain.social.FeedCount;
import com.fitset.core.domain.social.FeedLike;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface FeedLikeRepository extends Repository<FeedLike, UUID> {

    boolean existsByFeedIdAndUserId(UUID feedId, UUID userId);

    long countByFeedId(UUID feedId);

    @Query("""
            select new com.fitset.core.domain.social.FeedCount(l.feedId, count(l))
            from FeedLike l
            where l.feedId in :feedIds
            group by l.feedId""")
    List<FeedCount> countAllByFeedIdIn(@Param("feedIds") Collection<UUID> feedIds);

    @Query("select l.feedId from FeedLike l where l.userId = :userId and l.feedId in :feedIds")
    List<UUID> findFeedIdsLikedBy(@Param("userId") UUID userId, @Param("feedIds") Collection<UUID> feedIds);

    FeedLike save(FeedLike feedLike);

    void deleteByFeedIdAndUserId(UUID feedId, UUID userId);

    void deleteAllByFeedId(UUID feedId);

    @Modifying
    @Query("""
            delete from FeedLike l
            where l.userId = :userId
               or l.feedId in (select f.id from Feed f where f.userId = :userId)""")
    void deleteAllInvolvingUser(@Param("userId") UUID userId);
}
