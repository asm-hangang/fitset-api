package com.fitset.api.routine.usecase.mapper;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.routine.usecase.GetRoutinesUseCase.Output;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.workout.RoutineLastPerformed;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.data.domain.Slice;

public final class GetRoutinesMapper {

    private GetRoutinesMapper() {
    }

    public static Output toOutput(
            Slice<Routine> routines,
            List<RoutineLastPerformed> lastPerformed,
            List<Exercise> exercises
    ) {
        Map<UUID, Instant> lastPerformedAtByRoutineId = lastPerformed.stream()
                .collect(toMap(RoutineLastPerformed::routineId, RoutineLastPerformed::lastPerformedAt));
        Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

        return new Output(
                routines.getContent().stream()
                        .map(routine -> new Output.Routine(
                                routine.getId(),
                                routine.getName(),
                                routine.isAiGenerated(),
                                routine.getExercises().size(),
                                routine.setCount(),
                                lastPerformedAtByRoutineId.get(routine.getId()),
                                routine.getUpdatedAt(),
                                routine.getDeletedAt(),
                                routine.getExercises().stream()
                                        .map(routineExercise -> exerciseById.get(routineExercise.getExerciseId()))
                                        .map(exercise -> new Output.Routine.Exercise(exercise.getId(), exercise.getName()))
                                        .toList()))
                        .toList(),
                routines.hasNext());
    }
}
