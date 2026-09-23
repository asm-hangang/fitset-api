package com.fitset.social.repository;

import com.fitset.social.domain.FeedComment;
import com.fitset.social.domain.FeedCount;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface FeedCommentRepository extends Repository<FeedComment, UUID> {

    List<FeedComment> findAllByFeedIdOrderByCreatedAtAscIdAsc(UUID feedId);

    Optional<FeedComment> findByIdAndFeedId(UUID id, UUID feedId);

    List<FeedComment> findAllByIdIn(Collection<UUID> ids);

    @Query("""
            select new com.fitset.social.domain.FeedCount(c.feedId, count(c))
            from FeedComment c
            where c.feedId in :feedIds
            group by c.feedId""")
    List<FeedCount> countAllByFeedIdIn(@Param("feedIds") Collection<UUID> feedIds);

    FeedComment save(FeedComment feedComment);

    void delete(FeedComment feedComment);

    void deleteAllByFeedId(UUID feedId);

    @Modifying
    @Query("""
            delete from FeedComment c
            where c.userId = :userId
               or c.feedId in (select f.id from Feed f where f.userId = :userId)""")
    void deleteAllInvolvingUser(@Param("userId") UUID userId);
}
