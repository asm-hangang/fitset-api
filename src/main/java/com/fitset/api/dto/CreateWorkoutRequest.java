package com.fitset.api.dto;

import static java.util.Objects.requireNonNull;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.domain.exercise.Exercise;
import com.fitset.domain.exercise.ExerciseType;
import com.fitset.domain.social.feed.domain.Feed;
import com.fitset.domain.social.feed.domain.FeedSharing;
import com.fitset.domain.social.feed.domain.FeedVisibility;
import com.fitset.domain.training.workout.domain.HeartRateBar;
import com.fitset.domain.training.workout.domain.Workout;
import com.fitset.domain.training.workout.domain.WorkoutExercise;
import com.fitset.domain.training.workout.domain.WorkoutHeartRate;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record CreateWorkoutRequest(
        @NotNull UUID clientId,
        @Nullable UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull Integer activeDuration,
        @NotEmpty @Valid List<@NotNull ExerciseRequest> exercises,
        @Valid @Nullable HeartRateRequest heartRate,
        @NotNull @Valid FeedRequest feed
) {

    public record ExerciseRequest(
            @NotNull UUID exerciseId,
            @NotEmpty @Valid List<@NotNull SetRequest> sets
    ) {
    }

    public record SetRequest(
            @Nullable BigDecimal weight,
            @Nullable Integer reps,
            @Nullable Integer duration,
            @Nullable Integer rest
    ) {
    }

    public record HeartRateRequest(
            @NotNull Integer averageBpm,
            @NotNull Integer maxBpm,
            @NotNull @Valid List<BarRequest> bars,
            @NotNull List<@NotNull Integer> zoneSeconds
    ) {
    }

    public record BarRequest(
            @NotNull Integer min,
            @NotNull Integer max
    ) {
    }

    public record FeedRequest(
            @Nullable String content,
            @NotNull FeedVisibility visibility,
            @Nullable Boolean hideWeight,
            @Nullable Boolean hideHeartRate
    ) {
    }

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(ExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public Workout toWorkout(UUID userId, List<Exercise> exercises) {
        Workout workout = new Workout(userId, clientId, routineId, startedAt, endedAt, activeDuration);
        Map<UUID, ExerciseType> exerciseTypeById = exercises.stream()
                .collect(toMap(Exercise::getId, Exercise::getExerciseType));
        for (ExerciseRequest exercise : this.exercises) {
            ExerciseType exerciseType = requireNonNull(exerciseTypeById.get(exercise.exerciseId()));
            WorkoutExercise added = workout.addExercise(exercise.exerciseId());
            exercise.sets().forEach(set -> added.addSet(
                    exerciseType, set.weight(), set.reps(), set.duration(), set.rest() == null ? 0 : set.rest()));
        }

        return workout;
    }

    public Optional<WorkoutHeartRate> toHeartRate(Workout workout) {
        return Optional.ofNullable(heartRate)
                .map(heartRate -> new WorkoutHeartRate(workout, heartRate.averageBpm(), heartRate.maxBpm(),
                        toBars(heartRate.bars()), heartRate.zoneSeconds()));
    }

    public Feed toFeed(Workout workout) {
        FeedSharing sharing = new FeedSharing(feed.visibility(), feed.hideWeight(), feed.hideHeartRate());

        return new Feed(workout, feed.content(), sharing);
    }

    private static List<HeartRateBar> toBars(List<BarRequest> bars) {
        return bars.stream()
                .map(bar -> bar == null ? null : new HeartRateBar(bar.min(), bar.max()))
                .toList();
    }
}
