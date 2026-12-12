package com.fitset.core.training.domain;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableMap;

import com.fitset.core.exercise.domain.ExerciseMuscle;
import com.fitset.core.exercise.domain.ExerciseMuscles;
import com.fitset.core.exercise.domain.MuscleCategory;
import com.fitset.core.exercise.domain.MuscleRole;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class WorkoutMuscleAnalysis {
    private static final int FULL_ACTIVATION = 100;

    private final List<WorkoutExercise> exercises;
    private final Map<UUID, List<ExerciseMuscle>> byExercise;
    private final Map<UUID, MuscleCategory> byId;
    private final Set<UUID> primaryIds;

    public WorkoutMuscleAnalysis(Workout workout, ExerciseMuscles exerciseMuscles, List<MuscleCategory> muscles) {
        exercises = List.copyOf(workout.getExercises());
        byExercise = exerciseMuscles.values().stream().collect(groupingBy(ExerciseMuscle::getExerciseId));
        byId = muscles.stream().collect(toMap(MuscleCategory::getId, identity()));
        primaryIds = muscleIdsOf(MuscleRole.PRIMARY);
    }

    public List<MuscleCategory> primaryMuscles() {
        return resolve(primaryIds);
    }

    public List<MuscleCategory> secondaryMuscles() {
        Set<UUID> secondaryIds = muscleIdsOf(MuscleRole.SECONDARY);
        secondaryIds.removeAll(primaryIds);
        return resolve(secondaryIds);
    }

    private Set<UUID> muscleIdsOf(MuscleRole role) {
        Set<UUID> ids = new LinkedHashSet<>();
        for (WorkoutExercise exercise : exercises) {
            for (ExerciseMuscle muscle : byExercise.getOrDefault(exercise.getExerciseId(), List.of())) {
                if (muscle.getRole() == role) {
                    ids.add(muscle.getMuscleId());
                }
            }
        }
        return ids;
    }

    private List<MuscleCategory> resolve(Set<UUID> ids) {
        return ids.stream().map(id -> requireNonNull(byId.get(id))).toList();
    }

    public Map<UUID, Integer> activations() {
        Map<UUID, Double> effectiveSets = new HashMap<>();
        for (WorkoutExercise exercise : exercises) {
            for (ExerciseMuscle muscle : byExercise.getOrDefault(exercise.getExerciseId(), List.of())) {
                effectiveSets.merge(
                        muscle.getMuscleId(),
                        exercise.getSets().size() * muscle.getRole().getWeight(),
                        Double::sum);
            }
        }
        double max = effectiveSets.values().stream()
                .mapToDouble(Double::doubleValue)
                .max()
                .orElse(0);
        if (max == 0) {
            return Map.of();
        }
        return effectiveSets.entrySet().stream().collect(toUnmodifiableMap(Map.Entry::getKey, entry ->
                (int) Math.round(entry.getValue() / max * FULL_ACTIVATION)));
    }
}
