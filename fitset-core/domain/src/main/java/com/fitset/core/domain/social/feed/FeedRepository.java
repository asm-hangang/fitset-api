package com.fitset.core.domain.social.feed;

import com.fitset.core.domain.common.exception.custom.FitsetClientErrorException;
import com.fitset.core.domain.common.exception.errorcode.ClientErrorCode;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface FeedRepository extends Repository<Feed, UUID> {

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
            select f from Feed f
            where f.userId = :userId and f.sharing.visibility in :visibilities
            order by f.createdAt desc, f.id desc""")
    Slice<Feed> findPageByUserId(
            @Param("userId") UUID userId,
            @Param("visibilities") Collection<FeedVisibility> visibilities,
            Pageable pageable
    );

    @Query("""
            select f from Feed f
            order by f.createdAt desc, f.id desc""")
    Slice<Feed> findLatestPage(Pageable pageable);

    Optional<Feed> findById(UUID id);

    default Feed getById(UUID id) {
        return findById(id)
                .orElseThrow(() -> new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND));
    }

    List<Feed> findAllByIdIn(Collection<UUID> ids);

    List<Feed> findAllByIdInOrderByCreatedAtDescIdDesc(Collection<UUID> ids);

    long count();

    long countByUserId(UUID userId);

    boolean existsById(UUID id);

    default void verifyExistsById(UUID id) {
        if (!existsById(id)) {
            throw new FitsetClientErrorException(ClientErrorCode.FEED_NOT_FOUND);
        }
    }

    Optional<Feed> findByWorkoutId(UUID workoutId);

    Feed save(Feed feed);

    void delete(Feed feed);

    void deleteAllByUserId(UUID userId);
}
