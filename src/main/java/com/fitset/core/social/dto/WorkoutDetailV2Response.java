package com.fitset.core.social.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseType;
import com.fitset.core.training.domain.HeartRateBar;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutExercise;
import com.fitset.core.training.domain.WorkoutExerciseSet;
import com.fitset.core.training.domain.WorkoutHeartRate;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record WorkoutDetailV2Response(
        UUID id,
        @Nullable UUID routineId,
        Instant startedAt,
        Instant endedAt,
        int pause,
        int activeDuration,
        @Nullable Integer calories,
        List<ExerciseResponse> exercises,
        @Nullable HeartRateResponse heartRate,
        @Nullable UUID feedId
) {

    public record ExerciseResponse(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int sortOrder,
            List<SetResponse> sets
    ) {
    }

    public record SetResponse(
            UUID id,
            int sortOrder,
            @Nullable BigDecimal weight,
            @Nullable Integer reps,
            @Nullable Integer duration,
            int rest,
            @Nullable BigDecimal oneRepMax,
            boolean personalRecord
    ) {
    }

    public record HeartRateResponse(
            int averageBpm,
            @Nullable Integer maxBpm,
            List<BarResponse> bars,
            List<Integer> zoneSeconds
    ) {
    }

    public record BarResponse(
            int min,
            int max
    ) {
    }

    public static WorkoutDetailV2Response of(
            Workout workout,
            List<Exercise> exercises,
            List<UUID> personalRecordIds,
            @Nullable BigDecimal bodyWeight,
            @Nullable WorkoutHeartRate heartRate,
            @Nullable UUID feedId,
            boolean weightHidden,
            UUID viewerId
    ) {
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));
        Set<UUID> personalRecordSetIds = Set.copyOf(personalRecordIds);

        return new WorkoutDetailV2Response(
                workout.getId(),
                workout.getRoutineId(),
                workout.getStartedAt(),
                workout.getEndedAt(),
                workout.pause(),
                workout.getActiveDuration(),
                bodyWeight == null ? null : workout.calories(bodyWeight),
                workout.getExercises().stream()
                        .map(workoutExercise -> toExercise(
                                workoutExercise,
                                requireNonNull(exerciseById.get(workoutExercise.getExerciseId())),
                                personalRecordSetIds,
                                weightHidden))
                        .toList(),
                heartRate == null ? null : toHeartRate(heartRate, viewerId),
                feedId);
    }

    private static ExerciseResponse toExercise(
            WorkoutExercise workoutExercise,
            Exercise exercise,
            Set<UUID> personalRecordSetIds,
            boolean weightHidden
    ) {
        return new ExerciseResponse(
                workoutExercise.getId(),
                exercise.getId(),
                exercise.getName(),
                exercise.getExerciseType(),
                workoutExercise.getSortOrder(),
                workoutExercise.getSets().stream()
                        .map(set -> toSet(set, personalRecordSetIds.contains(set.getId()), weightHidden))
                        .toList());
    }

    private static SetResponse toSet(WorkoutExerciseSet set, boolean personalRecord, boolean weightHidden) {
        return new SetResponse(
                set.getId(),
                set.getSortOrder(),
                weightHidden ? null : set.getWeight(),
                set.getReps(),
                set.getDuration(),
                set.getRest(),
                weightHidden ? null : set.oneRepMax(),
                personalRecord);
    }

    private static HeartRateResponse toHeartRate(WorkoutHeartRate heartRate, UUID viewerId) {
        return new HeartRateResponse(
                heartRate.getAverageBpm(),
                heartRate.isMaxBpmHiddenFrom(viewerId) ? null : heartRate.getMaxBpm(),
                toBars(heartRate.getBars()),
                heartRate.getZoneSeconds());
    }

    private static List<BarResponse> toBars(List<HeartRateBar> bars) {
        return bars.stream()
                .map(bar -> bar == null ? null : new BarResponse(bar.min(), bar.max()))
                .toList();
    }
}
