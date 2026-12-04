package com.fitset.admin.metrics.domain;

import java.util.List;

public record WorkoutMetricsSnapshot(
        MetricsPeriod period,
        WorkoutTotal total,
        WorkoutTotal previousTotal,
        ExerciseStats exerciseStats,
        ExerciseStats previousExerciseStats,
        List<DailyWorkout> dailyWorkouts,
        DailyCounts dailySets,
        List<WorkoutTimeSlot> timeSlots,
        List<WorkoutDurationCount> durations) {}
