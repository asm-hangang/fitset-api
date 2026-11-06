package com.fitset.domain.social.feed.repository;

import com.fitset.domain.social.feed.domain.FeedFanOutOutbox;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FeedFanOutOutboxRepository extends JpaRepository<FeedFanOutOutbox, UUID> {

    List<FeedFanOutOutbox> findAllByCreatedAtBeforeOrderByCreatedAt(Instant before, Pageable pageable);

    @Modifying
    @Query("delete from FeedFanOutOutbox o where o.feedId = :feedId")
    void deleteByFeedId(@Param("feedId") UUID feedId);
}
