package com.fitset.domain.social.feed.domain;

import static java.util.Objects.requireNonNull;

import com.fitset.domain.exercise.ExerciseMuscles;
import com.fitset.domain.exercise.muscle.MuscleCategory;
import com.fitset.domain.training.workout.domain.Workout;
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
        List<Muscle> secondaryMuscles
) {

    public record Muscle(
            UUID muscleId,
            String name,
            int activation
    ) {
    }

    public static FeedWorkoutCard of(Workout workout, ExerciseMuscles exerciseMuscles, List<MuscleCategory> muscles) {
        Map<UUID, Integer> activationByMuscleId = workout.muscleActivations(exerciseMuscles);

        return new FeedWorkoutCard(
                workout.getId(),
                workout.title(exerciseMuscles, muscles),
                workout.getStartedAt(),
                workout.getActiveDuration(),
                workout.getExercises().size(),
                workout.setCount(),
                workout.getTotalVolume(),
                workout.maxWeight(),
                toMuscles(workout.primaryMuscles(exerciseMuscles, muscles), activationByMuscleId),
                toMuscles(workout.secondaryMuscles(exerciseMuscles, muscles), activationByMuscleId));
    }

    private static List<Muscle> toMuscles(List<MuscleCategory> muscles, Map<UUID, Integer> activationByMuscleId) {
        return muscles.stream()
                .map(muscle -> new Muscle(
                        muscle.getId(),
                        muscle.getName(),
                        requireNonNull(activationByMuscleId.get(muscle.getId()))))
                .toList();
    }
}
