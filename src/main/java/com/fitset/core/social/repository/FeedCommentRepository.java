package com.fitset.core.social.repository;

import com.fitset.core.social.domain.FeedComment;
import com.fitset.core.social.domain.FeedCount;
import com.fitset.core.social.domain.FeedCounts;
import com.fitset.global.exception.FitsetClientErrorException;
import com.fitset.global.exception.code.ClientErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FeedCommentRepository extends JpaRepository<FeedComment, UUID> {

    List<FeedComment> findAllByFeedIdAndUserIdNotInOrderByCreatedAtAscIdAsc(UUID feedId, Collection<UUID> userIds);

    List<FeedComment> findAllByFeedIdOrderByCreatedAtAscIdAsc(UUID feedId);

    @Query("""
            select c from FeedComment c
            order by c.createdAt desc, c.id desc""")
    Slice<FeedComment> findLatestPage(Pageable pageable);

    default FeedComment getById(UUID id) {
        return findById(id).orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
    }

    Optional<FeedComment> findByIdAndFeedId(UUID id, UUID feedId);

    default FeedComment getByIdAndFeedId(UUID id, UUID feedId) {
        return findByIdAndFeedId(id, feedId)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND));
    }

    boolean existsByIdAndFeedId(UUID id, UUID feedId);

    default void verifyExistsByIdAndFeedId(UUID id, UUID feedId) {
        if (!existsByIdAndFeedId(id, feedId)) {
            throw new FitsetClientErrorException(ClientErrorCode.COMMENT_NOT_FOUND);
        }
    }

    List<FeedComment> findAllByIdIn(Collection<UUID> ids);

    @Query(
            """
            select new com.fitset.core.social.domain.FeedCount(c.feedId, count(c))
            from FeedComment c
            where c.feedId in :feedIds
            group by c.feedId""")
    FeedCounts countAllByFeedIdIn(@Param("feedIds") Collection<UUID> feedIds);

    @Query(
            """
            select new com.fitset.core.social.domain.FeedCount(c.feedId, count(c))
            from FeedComment c
            where c.userId = :userId
            group by c.feedId""")
    List<FeedCount> countAllByUserIdGroupByFeedId(@Param("userId") UUID userId);

    @Query("select distinct c.feedId from FeedComment c")
    List<UUID> findDistinctFeedIds();

    void deleteAllByFeedId(UUID feedId);

    @Modifying
    @Query(
            """
            delete from FeedComment c
            where c.userId = :userId
               or c.feedId in (select f.id from Feed f where f.userId = :userId)""")
    void deleteAllInvolvingUser(@Param("userId") UUID userId);
}
