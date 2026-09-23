package com.fitset.social.repository;

import com.fitset.social.domain.Feed;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

public interface FeedRepository extends Repository<Feed, UUID> {

    @Query("select f from Feed f order by f.createdAt desc, f.id desc")
    Slice<Feed> findPage(Pageable pageable);

    @Query("select f from Feed f where f.userId = :userId order by f.createdAt desc, f.id desc")
    Slice<Feed> findPageByUserId(@Param("userId") UUID userId, Pageable pageable);

    Optional<Feed> findById(UUID id);

    boolean existsById(UUID id);

    boolean existsByWorkoutId(UUID workoutId);

    Feed save(Feed feed);

    void delete(Feed feed);
}
