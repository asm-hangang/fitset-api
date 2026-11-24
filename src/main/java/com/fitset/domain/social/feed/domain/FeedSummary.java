package com.fitset.domain.social.feed.domain;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.training.workout.domain.Workout;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record FeedSummary(
        UUID feedId,
        UUID userId,
        UUID workoutId,
        String title,
        @Nullable String content
) {

    public static List<FeedSummary> listOf(
            List<Feed> feeds,
            List<Workout> workouts,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles
    ) {
        Map<UUID, Workout> workoutById = workouts.stream().collect(toMap(Workout::getId, identity()));

        return feeds.stream()
                .map(feed -> new FeedSummary(
                        feed.getId(),
                        feed.getUserId(),
                        feed.getWorkoutId(),
                        requireNonNull(workoutById.get(feed.getWorkoutId())).title(exerciseMuscles, muscles),
                        feed.getContent()))
                .toList();
    }
}
