package com.fitset.core.domain.social.repository;

import com.fitset.core.domain.social.CommentLikeCount;
import com.fitset.core.domain.social.FeedCommentLike;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface FeedCommentLikeRepository extends Repository<FeedCommentLike, UUID> {

    boolean existsByCommentIdAndUserId(UUID commentId, UUID userId);

    @Query("""
            select new com.fitset.core.domain.social.CommentLikeCount(l.commentId, count(l))
            from FeedCommentLike l
            where l.feedId = :feedId
            group by l.commentId""")
    List<CommentLikeCount> countAllByFeedId(@Param("feedId") UUID feedId);

    @Query("select l.commentId from FeedCommentLike l where l.feedId = :feedId and l.userId = :userId")
    List<UUID> findCommentIdsLikedBy(@Param("feedId") UUID feedId, @Param("userId") UUID userId);

    FeedCommentLike save(FeedCommentLike feedCommentLike);

    void deleteByCommentIdAndUserId(UUID commentId, UUID userId);

    void deleteAllByCommentId(UUID commentId);

    void deleteAllByFeedId(UUID feedId);

    @Modifying
    @Query("""
            delete from FeedCommentLike l
            where l.userId = :userId
               or l.feedId in (select f.id from Feed f where f.userId = :userId)
               or l.commentId in (select c.id from FeedComment c where c.userId = :userId)""")
    void deleteAllInvolvingUser(@Param("userId") UUID userId);
}
