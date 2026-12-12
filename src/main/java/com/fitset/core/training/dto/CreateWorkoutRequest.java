package com.fitset.core.training.dto;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.core.exercise.domain.Exercises;
import com.fitset.core.social.domain.FeedVisibility;
import com.fitset.core.training.domain.HeartRateBar;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutPeriod;
import com.fitset.core.training.domain.WorkoutShare;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record CreateWorkoutRequest(
        @NotNull UUID clientId,
        @Nullable UUID routineId,
        @NotNull Instant startedAt,
        @NotNull Instant endedAt,
        @NotNull Integer activeDuration,
        @NotEmpty @Valid List<@NotNull WorkoutExerciseRequest> exercises,
        @Valid @Nullable HeartRateRequest heartRate,
        @NotNull @Valid FeedRequest feed) {

    public record HeartRateRequest(
            @NotNull Integer averageBpm,
            @NotNull Integer maxBpm,
            @NotNull @Valid List<BarRequest> bars,
            @NotNull List<@NotNull Integer> zoneSeconds) {}

    public record BarRequest(@NotNull Integer min, @NotNull Integer max) {}

    public record FeedRequest(
            @Nullable String content,
            @NotNull FeedVisibility visibility,
            @Nullable Boolean hideWeight,
            @Nullable Boolean hideHeartRate) {}

    public Set<UUID> exerciseIds() {
        return exercises.stream().map(WorkoutExerciseRequest::exerciseId).collect(toUnmodifiableSet());
    }

    public Workout toWorkout(UUID userId, Exercises exercises, Instant now) {
        Workout workout = new Workout(
                userId,
                clientId,
                routineId,
                new WorkoutPeriod(startedAt, endedAt, activeDuration, now),
                WorkoutExerciseRequest.toSpecs(this.exercises, exercises));
        if (heartRate != null) {
            workout.recordHeartRate(
                    heartRate.averageBpm(), heartRate.maxBpm(), toBars(heartRate.bars()), heartRate.zoneSeconds());
        }

        return workout;
    }

    public WorkoutShare toShare() {
        return new WorkoutShare(
                feed.content(), feed.visibility() == FeedVisibility.PUBLIC, feed.hideWeight(), feed.hideHeartRate());
    }

    private static List<HeartRateBar> toBars(List<BarRequest> bars) {
        return bars.stream()
                .map(bar -> bar == null ? null : new HeartRateBar(bar.min(), bar.max()))
                .toList();
    }
}
