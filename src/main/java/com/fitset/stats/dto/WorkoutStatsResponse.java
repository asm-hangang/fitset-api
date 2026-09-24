package com.fitset.stats.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Muscle;
import com.fitset.stats.domain.ExerciseVolume;
import com.fitset.stats.domain.MuscleVolume;
import com.fitset.stats.domain.StatsPeriod;
import com.fitset.stats.domain.WorkoutTotal;
import com.fitset.user.domain.BodyWeightHistory;
import com.fitset.workout.domain.Workout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WorkoutStatsResponse(
        InnerPeriodResponse period,
        int workoutCount,
        int workoutDays,
        int totalActiveDuration,
        int totalSetCount,
        int totalReps,
        BigDecimal totalVolume,
        Integer totalCalories,
        List<InnerMuscleVolumeResponse> muscleDistribution
) {

    private static final int SET_COUNT_SCALE = 1;
    private static final int VOLUME_SCALE = 2;

    public static WorkoutStatsResponse of(
            StatsPeriod period,
            WorkoutTotal total,
            List<ExerciseVolume> volumes,
            List<MuscleVolume> muscleDistribution,
            Collection<Muscle> muscles,
            List<Workout> workouts,
            List<BodyWeightHistory> bodyWeights
    ) {
        Map<UUID, Muscle> musclesById = muscles.stream().collect(toMap(Muscle::getId, identity()));

        return new WorkoutStatsResponse(
                new InnerPeriodResponse(period.from(), period.to()),
                total.workoutCount(),
                total.workoutDays(),
                total.totalActiveDuration(),
                volumes.stream().mapToInt(ExerciseVolume::setCount).sum(),
                volumes.stream().mapToInt(ExerciseVolume::reps).sum(),
                scaled(volumes.stream().map(ExerciseVolume::volume).reduce(BigDecimal.ZERO, BigDecimal::add),
                        VOLUME_SCALE),
                bodyWeights.isEmpty() ? null : workouts.stream()
                        .mapToInt(workout -> workout.calories(bodyWeightAt(workout.getStartedAt(), bodyWeights)))
                        .sum(),
                muscleDistribution.stream()
                        .map(volume -> InnerMuscleVolumeResponse.of(volume, musclesById.get(volume.muscleId())))
                        .toList());
    }

    private static BigDecimal bodyWeightAt(Instant startedAt, List<BodyWeightHistory> newestFirst) {
        return newestFirst.stream()
                .filter(history -> !history.getMeasuredAt().isAfter(startedAt))
                .findFirst()
                .orElse(newestFirst.getLast())
                .getWeight();
    }

    private static BigDecimal scaled(BigDecimal value, int scale) {
        return value.setScale(scale, RoundingMode.HALF_UP);
    }

    public record InnerPeriodResponse(
            LocalDate from,
            LocalDate to
    ) {
    }

    public record InnerMuscleVolumeResponse(
            UUID muscleId,
            String name,
            BigDecimal setCount,
            BigDecimal volume
    ) {

        static InnerMuscleVolumeResponse of(MuscleVolume volume, Muscle muscle) {
            return new InnerMuscleVolumeResponse(muscle.getId(), muscle.getName(),
                    scaled(volume.setCount(), SET_COUNT_SCALE),
                    scaled(volume.volume(), VOLUME_SCALE));
        }
    }
}
