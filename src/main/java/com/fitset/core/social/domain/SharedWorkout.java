package com.fitset.core.social.domain;

import com.fitset.core.training.domain.Workout;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record SharedWorkout(Workout workout, @Nullable Feed feed) {

    public void verifyVisibleTo(UUID viewerId, boolean blocked) {
        if (feed == null) {
            workout.verifyOwner(viewerId);
            return;
        }

        feed.verifyVisibleTo(viewerId, blocked);
    }

    public @Nullable UUID feedId() {
        return feed == null ? null : feed.getId();
    }

    public boolean isWeightHiddenFrom(UUID viewerId) {
        return feed != null && feed.isWeightHiddenFrom(viewerId);
    }

    public boolean isHeartRateHiddenFrom(UUID viewerId) {
        return feed != null && feed.isHeartRateHiddenFrom(viewerId);
    }
}
