package com.fitset.social.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.ExerciseMuscle;
import com.fitset.exercise.domain.Muscle;
import com.fitset.exercise.domain.MuscleRole;
import com.fitset.social.domain.Feed;
import com.fitset.social.domain.FeedVisibility;
import com.fitset.workout.domain.Workout;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public record CreateFeedRequest(
        @NotNull UUID workoutId,
        @Size(max = 500) String content,
        FeedVisibility visibility,
        Boolean hideWeight
) {

    public Feed toFeed(Workout workout, List<ExerciseMuscle> exerciseMuscles, List<Muscle> muscles) {
        Map<UUID, List<ExerciseMuscle>> exerciseMusclesByExerciseId = exerciseMuscles.stream()
                .collect(groupingBy(ExerciseMuscle::getExerciseId));
        Map<UUID, Muscle> muscleById = muscles.stream().collect(toMap(Muscle::getId, identity()));
        Set<UUID> primaryIds = new LinkedHashSet<>();
        Set<UUID> secondaryIds = new LinkedHashSet<>();
        workout.getExercises().forEach(exercise ->
                exerciseMusclesByExerciseId.getOrDefault(exercise.getExerciseId(), List.of())
                        .forEach(exerciseMuscle -> {
                            if (exerciseMuscle.getRole() == MuscleRole.PRIMARY) {
                                primaryIds.add(exerciseMuscle.getMuscleId());
                            } else {
                                secondaryIds.add(exerciseMuscle.getMuscleId());
                            }
                        }));
        secondaryIds.removeAll(primaryIds);

        return new Feed(
                workout,
                primaryIds.stream().map(muscleById::get).toList(),
                secondaryIds.stream().map(muscleById::get).toList(),
                content,
                visibility == null ? FeedVisibility.PUBLIC : visibility,
                Boolean.TRUE.equals(hideWeight));
    }
}
