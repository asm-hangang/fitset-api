package com.fitset.workout.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.workout.domain.HeartRateBar;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutHeartRate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public record CreateWorkoutRequest(
        @NotNull UUID clientId,
        UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull @PositiveOrZero Integer activeDuration,
        @NotEmpty @Size(max = 100) @Valid List<InnerExerciseRequest> exercises,
        @Valid InnerHeartRateRequest heartRate,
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

    public Optional<WorkoutHeartRate> toHeartRate(Workout workout) {
        return Optional.ofNullable(heartRate).map(summary -> summary.toHeartRate(workout));
    }

    public Feed toFeed(Workout workout) {
        return new Feed(workout, feed.content(), feed.visibility(), Boolean.TRUE.equals(feed.hideWeight()),
                !Boolean.FALSE.equals(feed.hideHeartRate()));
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

    public record InnerHeartRateRequest(
            @NotNull @Positive Integer averageBpm,
            @NotNull @Positive Integer maxBpm,
            @NotNull @Size(min = 40, max = 40) List<@Valid HeartRateBar> bars,
            @NotNull @Size(min = 5, max = 5) List<@NotNull @PositiveOrZero Integer> zoneSeconds
    ) {

        private WorkoutHeartRate toHeartRate(Workout workout) {
            return new WorkoutHeartRate(workout, averageBpm, maxBpm, bars, zoneSeconds);
        }
    }

    public record InnerFeedRequest(
            @Size(max = 500) String content,
            @NotNull FeedVisibility visibility,
            Boolean hideWeight,
            Boolean hideHeartRate
    ) {
    }
}
