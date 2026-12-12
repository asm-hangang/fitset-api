package com.fitset.core.social.store;

import com.fitset.core.social.domain.FeedReaction;
import com.fitset.core.social.domain.FeedReactionCount;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FeedReactionCountStore {
    List<FeedReactionCount> findAllByFeedIdIn(Collection<UUID> feedIds);

    void saveAllIfAbsent(Collection<FeedReactionCount> counts);

    boolean addIfCached(UUID feedId, FeedReaction reaction, long delta);

    void add(FeedReactionCount persisted, FeedReaction reaction, long delta);

    void touchAll(Collection<UUID> feedIds);

    Optional<Batch<FeedReactionCount>> beginFlush();

    Batch<UUID> beginReconcile();

    interface Batch<T> extends AutoCloseable {
        List<T> items();

        void verifyOwnership();

        void complete();

        @Override
        void close();
    }
}
