package com.fitset.api.routine.mapper;

import static java.util.Objects.requireNonNull;
import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.routine.GetRoutineUseCase.Output;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.routine.Routine;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GetRoutineMapper {

    private GetRoutineMapper() {
    }

    public static Output toOutput(Routine routine, List<Exercise> exercises) {
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

        return new Output(
                routine.getId(),
                routine.getName(),
                routine.isAiGenerated(),
                routine.getExercises().stream()
                        .map(routineExercise -> {
                            Exercise exercise = requireNonNull(exerciseById.get(routineExercise.getExerciseId()));
                            return new Output.Exercise(
                                    routineExercise.getId(),
                                    exercise.getId(),
                                    exercise.getName(),
                                    exercise.getExerciseType(),
                                    routineExercise.getSortOrder(),
                                    routineExercise.getSets().stream()
                                            .map(set -> new Output.Exercise.Set(
                                                    set.getId(),
                                                    set.getSortOrder(),
                                                    set.getDefaultWeight(),
                                                    set.getTargetReps(),
                                                    set.getTargetDuration()))
                                            .toList());
                        })
                        .toList());
    }
}
