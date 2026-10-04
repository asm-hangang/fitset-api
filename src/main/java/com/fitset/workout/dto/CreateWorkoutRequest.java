package com.fitset.workout.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public record CreateWorkoutRequest(
        @NotNull UUID clientId,
        UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull @PositiveOrZero Integer activeDuration,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises,
        @NotNull @Valid InnerFeedRequest feed
) {

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(InnerExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public Workout toWorkout(UUID userId) {
        Workout workout = new Workout(userId, clientId, routineId, startedAt, endedAt, activeDuration);
        addExercisesTo(workout);

        return workout;
    }

    public Feed toFeed(Workout workout) {
        return new Feed(workout, feed.content(), feed.visibility(), Boolean.TRUE.equals(feed.hideWeight()));
    }

    private void addExercisesTo(Workout workout) {
        exercises.forEach(exercise -> exercise.addTo(workout));
    }

    public record InnerExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Size(max = 100) @Valid List<InnerSetRequest> sets
    ) {

        private void addTo(Workout workout) {
            WorkoutExercise added = workout.addExercise(exerciseId);
            sets.forEach(set -> set.addTo(added));
        }
    }

    public record InnerSetRequest(
            @PositiveOrZero BigDecimal weight,
            @PositiveOrZero Integer reps,
            @PositiveOrZero Integer duration,
            @PositiveOrZero Integer rest
    ) {

        private void addTo(WorkoutExercise exercise) {
            exercise.addSet(weight, reps, duration, rest == null ? 0 : rest);
        }
    }

    public record InnerFeedRequest(
            @Size(max = 500) String content,
            @NotNull FeedVisibility visibility,
            Boolean hideWeight
    ) {
    }
}
