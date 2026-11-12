package com.fitset.domain.social.feed.repository;

import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedReactionCount;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.social.feed.domain.TimelineEntry;
import com.fitset.global.error.ClientErrorCode;
import com.fitset.global.error.FitsetClientErrorException;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FeedRepository extends JpaRepository<Feed, UUID> {

    @Query("""
            select f.id from Feed f
            where f.userId in :authorIds
              and (f.userId = :userId or f.sharing.visibility in :visibilities)
            order by f.createdAt desc, f.id desc""")
    Slice<UUID> findTimelineIdPage(
            @Param("userId") UUID userId,
            @Param("authorIds") Collection<UUID> authorIds,
            @Param("visibilities") Collection<FeedVisibility> visibilities,
            Pageable pageable
    );

    @Query("""
            select new com.fitset.domain.social.feed.domain.TimelineEntry(f.id, f.createdAt) from Feed f
            where f.userId in :authorIds
              and (f.userId = :userId or f.sharing.visibility in :visibilities)
            order by f.createdAt desc, f.id desc""")
    List<TimelineEntry> findTimelineEntries(
            @Param("userId") UUID userId,
            @Param("authorIds") Collection<UUID> authorIds,
            @Param("visibilities") Collection<FeedVisibility> visibilities,
            Pageable pageable
    );

    @Query("""
            select f.id from Feed f
            where f.userId = :userId and f.sharing.visibility in :visibilities
            order by f.createdAt desc, f.id desc""")
    Slice<UUID> findIdPageByUserId(
            @Param("userId") UUID userId,
            @Param("visibilities") Collection<FeedVisibility> visibilities,
            Pageable pageable
    );

    @Query("""
            select f from Feed f
            where :userId is null or f.userId = :userId
            order by f.createdAt desc, f.id desc""")
    Slice<Feed> findLatestPage(@Param("userId") @Nullable UUID userId, Pageable pageable);

    default Feed getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
    }

    List<Feed> findAllByIdIn(Collection<UUID> ids);

    long countByUserId(UUID userId);

    default void verifyExistsById(UUID id) {
        if (!existsById(id)) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }
    }

    Optional<Feed> findByWorkoutId(UUID workoutId);

    @Query("""
            select new com.fitset.domain.social.feed.domain.FeedReactionCount(f.id, f.likeCount, f.commentCount)
            from Feed f
            where f.id in :ids""")
    List<FeedReactionCount> findReactionCountsByIdIn(@Param("ids") Collection<UUID> ids);

    @Modifying
    @Query("""
            update Feed f
            set f.likeCount = f.likeCount + :likeDelta, f.commentCount = f.commentCount + :commentDelta
            where f.id = :id""")
    void addReactionCounts(
            @Param("id") UUID id,
            @Param("likeDelta") long likeDelta,
            @Param("commentDelta") long commentDelta
    );

    @Modifying
    @Query("update Feed f set f.likeCount = :likeCount, f.commentCount = :commentCount where f.id = :id")
    void updateReactionCounts(
            @Param("id") UUID id,
            @Param("likeCount") long likeCount,
            @Param("commentCount") long commentCount
    );

    @Query("select f.id from Feed f where f.likeCount <> 0 or f.commentCount <> 0")
    List<UUID> findIdsWithReactionCounts();

    @Query("select f.id from Feed f where f.id in :ids")
    List<UUID> findIdsByIdIn(@Param("ids") Collection<UUID> ids);

    @Query("select f.id from Feed f where f.userId = :userId")
    List<UUID> findIdsByUserId(@Param("userId") UUID userId);

    void deleteAllByUserId(UUID userId);
}
