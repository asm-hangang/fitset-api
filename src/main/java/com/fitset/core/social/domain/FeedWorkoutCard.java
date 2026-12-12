package com.fitset.core.social.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.training.domain.Workout;
import com.fitset.core.training.domain.WorkoutMuscleAnalysis;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record FeedWorkoutCard(
        UUID workoutId,
        String title,
        Instant startedAt,
        int activeDuration,
        int exerciseCount,
        int setCount,
        BigDecimal totalVolume,
        @Nullable BigDecimal maxWeight,
        List<Muscle> primaryMuscles,
        List<Muscle> secondaryMuscles) {

    public record Muscle(UUID muscleId, String name, int activation) {}

    public static FeedWorkoutCard of(
            String title, Workout workout, ExerciseMuscles exerciseMuscles, List<MuscleCategory> muscles) {
        WorkoutMuscleAnalysis analysis = new WorkoutMuscleAnalysis(workout, exerciseMuscles, muscles);
        Map<UUID, Integer> activations = analysis.activations();

        return new FeedWorkoutCard(
                workout.getId(),
                title,
                workout.getStartedAt(),
                workout.getActiveDuration(),
                workout.getExercises().size(),
                workout.setCount(),
                workout.getTotalVolume(),
                workout.maxWeight(),
                toMuscles(analysis.primaryMuscles(), activations),
                toMuscles(analysis.secondaryMuscles(), activations));
    }

    private static List<Muscle> toMuscles(List<MuscleCategory> muscles, Map<UUID, Integer> activationByMuscleId) {
        return muscles.stream()
                .map(muscle -> new Muscle(
                        muscle.getId(), muscle.getName(), requireNonNull(activationByMuscleId.get(muscle.getId()))))
                .toList();
    }
}
