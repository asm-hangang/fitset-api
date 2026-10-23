package com.fitset.social.repository;

import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import jakarta.persistence.QueryHint;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.jpa.HibernateHints;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface FeedRepository extends Repository<Feed, UUID> {

    @QueryHints(@QueryHint(name = HibernateHints.HINT_QUERY_DATABASE, value = "idx_feed_user_created_at"))
    @Query("""
            select f from Feed f
            where f.userId in :authorIds
              and (f.userId = :userId or f.visibility <> :hidden)
            order by f.createdAt desc, f.id desc""")
    Slice<Feed> findTimelinePage(
            @Param("userId") UUID userId,
            @Param("authorIds") Collection<UUID> authorIds,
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
