package com.fitset.api.routine.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.routine.service.RoutineOwnershipService;
import com.fitset.api.routine.usecase.output.ExerciseOutput;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.routine.Routine;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetRoutineUseCase {

    private final RoutineOwnershipService routineOwnershipService;
    private final ExerciseRepository exerciseRepository;

    public record Input(
            UUID loginUserId,
            UUID routineId
    ) {
    }

    public record Output(
            UUID id,
            String name,
            boolean isAiGenerated,
            List<ExerciseOutput> exercises
    ) {

        static Output of(Routine routine, List<Exercise> exercises) {
            Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

            return new Output(
                    routine.getId(),
                    routine.getName(),
                    routine.isAiGenerated(),
                    routine.getExercises().stream()
                            .map(routineExercise -> ExerciseOutput.of(
                                    routineExercise, exerciseById.get(routineExercise.getExerciseId())))
                            .toList());
        }
    }

    public Output execute(Input input) {
        Routine routine = routineOwnershipService.getOwnedRoutine(input.loginUserId(), input.routineId());

        return Output.of(routine, exerciseRepository.findAllByIdIn(routine.exerciseIds()));
    }
}
