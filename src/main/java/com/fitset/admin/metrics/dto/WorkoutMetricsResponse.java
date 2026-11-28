package com.fitset.admin.metrics.dto;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.admin.metrics.domain.DailyCounts;
import com.fitset.admin.metrics.domain.DailyWorkout;
import com.fitset.admin.metrics.domain.ExerciseStats;
import com.fitset.admin.metrics.domain.MetricsPeriod;
import com.fitset.admin.metrics.domain.WorkoutDurationCount;
import com.fitset.admin.metrics.domain.WorkoutDurationRange;
import com.fitset.admin.metrics.domain.WorkoutTimeSlot;
import com.fitset.admin.metrics.domain.WorkoutTotal;
import com.fitset.core.exercise.domain.Exercise;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.global.infra.media.MediaProperties;
import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record WorkoutMetricsResponse(
        LocalDate startDate,
        LocalDate endDate,
        SummaryResponse current,
        SummaryResponse previous,
        List<DailyResponse> daily,
        List<ExerciseResponse> topExercises,
        List<MuscleResponse> muscles,
        List<DurationResponse> durations,
        List<TimeSlotResponse> timeSlots
) {

    private static final int TOP_EXERCISES = 10;

    public record SummaryResponse(
            long workoutCount,
            long userCount,
            long setCount,
            long exercisePerformedCount,
            long totalDuration,
            BigDecimal totalVolume
    ) {
    }

    public record DailyResponse(
            LocalDate date,
            long workoutCount,
            long userCount,
            long setCount,
            long totalDuration,
            BigDecimal totalVolume
    ) {
    }

    public record ExerciseResponse(
            UUID exerciseId,
            String name,
            String thumbnailUrl,
            long workoutCount,
            long userCount,
            long setCount
    ) {
    }

    public record MuscleResponse(
            UUID muscleId,
            String name,
            long setCount
    ) {
    }

    public record DurationResponse(
            int minMinutes,
            @Nullable Integer maxMinutes,
            long workoutCount
    ) {
    }

    public record TimeSlotResponse(
            DayOfWeek dayOfWeek,
            int hour,
            long workoutCount
    ) {
    }

    public static WorkoutMetricsResponse of(
            MetricsPeriod period,
            WorkoutTotal total,
            ExerciseStats exerciseStats,
            WorkoutTotal previousTotal,
            ExerciseStats previousExerciseStats,
            List<DailyWorkout> dailyWorkouts,
            DailyCounts dailySets,
            List<WorkoutTimeSlot> timeSlots,
            List<WorkoutDurationCount> durations,
            List<Exercise> exercises,
            ExerciseMuscles exerciseMuscles,
            List<MuscleCategory> muscles,
            MediaProperties mediaProperties
    ) {
        Map<LocalDate, DailyWorkout> workoutByDate = dailyWorkouts.stream().collect(toMap(DailyWorkout::date, identity()));
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));
        Map<UUID, MuscleCategory> muscleById = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));

        return new WorkoutMetricsResponse(
                period.startDate(),
                period.endDate(),
                toSummary(total, exerciseStats),
                toSummary(previousTotal, previousExerciseStats),
                period.dates().stream()
                        .map(date -> toDaily(date, workoutByDate.get(date), dailySets.countOn(date)))
                        .toList(),
                exerciseStats.top(TOP_EXERCISES).stream()
                        .filter(stat -> exerciseById.containsKey(stat.exerciseId()))
                        .map(stat -> {
                            Exercise exercise = requireNonNull(exerciseById.get(stat.exerciseId()));
                            return new ExerciseResponse(
                                    exercise.getId(),
                                    exercise.getName(),
                                    mediaProperties.url(exercise.getThumbnailKey()),
                                    stat.workoutCount(),
                                    stat.userCount(),
                                    stat.setCount());
                        })
                        .toList(),
                exerciseStats.setCountByPrimaryMuscle(exerciseMuscles).entrySet().stream()
                        .filter(entry -> muscleById.containsKey(entry.getKey()))
                        .map(entry -> new MuscleResponse(
                                entry.getKey(),
                                requireNonNull(muscleById.get(entry.getKey())).getName(),
                                entry.getValue()))
                        .sorted(Comparator.comparingLong(MuscleResponse::setCount).reversed()
                                .thenComparing(MuscleResponse::name))
                        .toList(),
                Arrays.stream(WorkoutDurationRange.values())
                        .map(range -> new DurationResponse(range.minMinutes(), range.maxMinutes(), range.countIn(durations)))
                        .toList(),
                timeSlots.stream()
                        .map(slot -> new TimeSlotResponse(slot.dayOfWeek(), slot.hour(), slot.workoutCount()))
                        .sorted(Comparator.comparing(TimeSlotResponse::dayOfWeek).thenComparingInt(TimeSlotResponse::hour))
                        .toList());
    }

    private static SummaryResponse toSummary(WorkoutTotal total, ExerciseStats exerciseStats) {
        return new SummaryResponse(
                total.workoutCount(),
                total.userCount(),
                exerciseStats.setCount(),
                exerciseStats.performedCount(),
                total.totalDuration(),
                total.totalVolume());
    }

    private static DailyResponse toDaily(LocalDate date, @Nullable DailyWorkout workout, long setCount) {
        if (workout == null) {
            return new DailyResponse(date, 0, 0, setCount, 0, BigDecimal.ZERO);
        }
        return new DailyResponse(
                date,
                workout.workoutCount(),
                workout.userCount(),
                setCount,
                workout.totalDuration(),
                workout.totalVolume());
    }
}
