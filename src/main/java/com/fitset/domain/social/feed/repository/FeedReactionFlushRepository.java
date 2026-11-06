package com.fitset.domain.social.feed.repository;

import com.fitset.domain.social.feed.domain.FeedReactionFlush;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FeedReactionFlushRepository extends JpaRepository<FeedReactionFlush, UUID> {

    boolean existsByBatchId(UUID batchId);

    @Modifying
    @Query("delete from FeedReactionFlush f where f.createdAt < :before")
    void deleteAllByCreatedAtBefore(@Param("before") Instant before);
}
