package com.fitset.stats.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Muscle;
import com.fitset.stats.domain.MuscleVolume;
import com.fitset.stats.domain.StatsPeriod;
import com.fitset.stats.domain.WorkoutStats;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record WorkoutStatsResponse(
        InnerPeriodResponse period,
        int workoutCount,
        int totalActiveDuration,
        int totalSetCount,
        int totalReps,
        BigDecimal totalVolume,
        List<InnerMuscleVolumeResponse> muscleDistribution
) {

    private static final int SET_COUNT_SCALE = 1;
    private static final int VOLUME_SCALE = 2;

    public static WorkoutStatsResponse of(WorkoutStats stats, Collection<Muscle> muscles) {
        Map<UUID, Muscle> musclesById = muscles.stream().collect(toMap(Muscle::id, identity()));

        return new WorkoutStatsResponse(
                InnerPeriodResponse.of(stats.period()),
                stats.workoutCount(),
                stats.totalActiveDuration(),
                stats.totalSetCount(),
                stats.totalReps(),
                scaled(stats.totalVolume(), VOLUME_SCALE),
                stats.muscleDistribution().stream()
                        .map(volume -> InnerMuscleVolumeResponse.of(volume, musclesById.get(volume.muscleId())))
                        .toList());
    }

    private static BigDecimal scaled(BigDecimal value, int scale) {
        return value.setScale(scale, RoundingMode.HALF_UP);
    }

    public record InnerPeriodResponse(
            LocalDate from,
            LocalDate to
    ) {

        public static InnerPeriodResponse of(StatsPeriod period) {
            return new InnerPeriodResponse(period.from(), period.to());
        }
    }

    public record InnerMuscleVolumeResponse(
            UUID muscleId,
            String name,
            BigDecimal setCount,
            BigDecimal volume
    ) {

        public static InnerMuscleVolumeResponse of(MuscleVolume volume, Muscle muscle) {
            return new InnerMuscleVolumeResponse(muscle.id(), muscle.name(),
                    scaled(volume.setCount(), SET_COUNT_SCALE),
                    scaled(volume.volume(), VOLUME_SCALE));
        }
    }
}
