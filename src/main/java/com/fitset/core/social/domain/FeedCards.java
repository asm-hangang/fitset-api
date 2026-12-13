package com.fitset.core.social.domain;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.training.domain.Workout;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

public record FeedCards(List<FeedCard> values) {

    public FeedCards {
        values = List.copyOf(values);
    }

    public static FeedCards of(
            List<Feed> feeds, List<Workout> workouts, ExerciseMuscles exerciseMuscles, List<MuscleCategory> muscles) {
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));

        return new FeedCards(feeds.stream()
                .map(feed -> FeedCard.of(
                        feed, requireNonNull(workoutById.get(feed.getWorkoutId())), exerciseMuscles, muscles))
                .toList());
    }

    public Optional<FeedCard> findById(UUID feedId) {
        return values.stream().filter(item -> item.feedId().equals(feedId)).findFirst();
    }

    public List<UUID> missingIdsAmong(List<UUID> feedIds) {
        Set<UUID> heldFeedIds = values.stream().map(FeedCard::feedId).collect(toUnmodifiableSet());

        return feedIds.stream().filter(feedId -> !heldFeedIds.contains(feedId)).toList();
    }

    public FeedCards mergedInOrderOf(List<UUID> feedIds, FeedCards others) {
        Map<UUID, FeedCard> cardById =
                Stream.concat(values.stream(), others.values.stream()).collect(toMap(FeedCard::feedId, identity()));

        return new FeedCards(
                feedIds.stream().map(cardById::get).filter(Objects::nonNull).toList());
    }

    public List<UUID> feedIds() {
        return values.stream().map(FeedCard::feedId).toList();
    }

    public List<UUID> authorIds() {
        return values.stream().map(FeedCard::userId).distinct().toList();
    }
}
