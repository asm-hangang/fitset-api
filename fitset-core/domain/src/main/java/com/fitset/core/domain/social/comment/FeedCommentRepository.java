package com.fitset.core.domain.social.comment;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import com.fitset.core.domain.social.feed.FeedCount;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface FeedCommentRepository extends Repository<FeedComment, UUID> {

    @Query("""
            select c from FeedComment c
            where c.feedId = :feedId
              and c.userId not in (select b.blockedId from Block b where b.blockerId = :viewerId)
              and c.userId not in (select b.blockerId from Block b where b.blockedId = :viewerId)
            order by c.createdAt asc, c.id asc""")
    List<FeedComment> findAllVisibleTo(@Param("feedId") UUID feedId, @Param("viewerId") UUID viewerId);

    @Query("""
            select c from FeedComment c
            order by c.createdAt desc, c.id desc""")
    Slice<FeedComment> findLatestPage(Pageable pageable);

    Optional<FeedComment> findById(UUID id);

    default FeedComment getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
    }

    Optional<FeedComment> findByIdAndFeedId(UUID id, UUID feedId);

    default FeedComment getByIdAndFeedId(UUID id, UUID feedId) {
        return findByIdAndFeedId(id, feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
    }

    default void verifyExistsByIdAndFeedId(UUID id, UUID feedId) {
        if (findByIdAndFeedId(id, feedId).isEmpty()) {
            throw new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND);
        }
    }

    List<FeedComment> findAllByIdIn(Collection<UUID> ids);

    @Query("""
            select new com.fitset.core.domain.social.feed.FeedCount(c.feedId, count(c))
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
