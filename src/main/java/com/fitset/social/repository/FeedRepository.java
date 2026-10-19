package com.fitset.social.repository;

import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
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
            select f from Feed f
            where f.userId = :userId
               or (f.userId in (select fo.followeeId from Follow fo where fo.followerId = :userId)
                   and f.visibility <> :hidden)
            order by f.createdAt desc, f.id desc""")
    Slice<Feed> findTimelinePage(
            @Param("userId") UUID userId,
            @Param("hidden") FeedVisibility hidden,
            Pageable pageable
    );

    @Query("""
            select f from Feed f
            where f.userId = :userId and f.visibility in :visibilities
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

    List<Feed> findAllByIdIn(Collection<UUID> ids);

    long count();

    long countByUserId(UUID userId);

    boolean existsById(UUID id);

    Optional<Feed> findByWorkoutId(UUID workoutId);

    Feed save(Feed feed);

    void delete(Feed feed);

    void deleteAllByUserId(UUID userId);
}
