package com.fitset.core.social.domain;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.training.domain.Workout;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record FeedCard(
        UUID feedId,
        UUID userId,
        @Nullable String content,
        FeedVisibility visibility,
        boolean hideWeight,
        boolean hideHeartRate,
        Instant createdAt,
        FeedWorkoutCard workout) {

    public static FeedCard of(
            Feed feed, Workout workout, ExerciseMuscles exerciseMuscles, List<MuscleCategory> muscles) {
        return new FeedCard(
                feed.getId(),
                feed.getUserId(),
                feed.getContent(),
                feed.getSharing().getVisibility(),
                feed.getSharing().isHideWeight(),
                feed.getSharing().isHideHeartRate(),
                feed.getCreatedAt(),
                FeedWorkoutCard.of(feed.getTitle(), workout, exerciseMuscles, muscles));
    }

    public boolean isOnTimelineOf(UUID ownerId, Set<UUID> authorIds) {
        return authorIds.contains(userId) && sharing().isVisibleTo(userId.equals(ownerId));
    }

    public boolean isWeightHiddenFrom(UUID viewerId) {
        return sharing().isWeightHiddenFrom(userId.equals(viewerId));
    }

    private FeedSharing sharing() {
        return new FeedSharing(visibility, hideWeight, hideHeartRate);
    }
}
