package com.fitset.api.routine.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.exercise.service.ExerciseService;
import com.fitset.api.routine.service.RoutineService;
import com.fitset.api.routine.usecase.input.ExerciseInput;
import com.fitset.core.domain.routine.Routine;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class UpdateRoutineUseCase {

    private final RoutineService routineService;
    private final ExerciseService exerciseService;

    public record Input(
            UUID loginUserId,
            UUID routineId,
            String name,
            boolean aiGenerated,
            List<ExerciseInput> exercises
    ) {

        Set<UUID> exerciseIds() {
            return exercises.stream().map(ExerciseInput::exerciseId).collect(toUnmodifiableSet());
        }

        Routine toRoutine(UUID userId, UUID clientId) {
            Routine routine = new Routine(userId, clientId, name, aiGenerated);
            exercises.forEach(exercise -> exercise.addTo(routine));

            return routine;
        }
    }

    public void execute(Input input) {
        Routine routine = routineService.getRoutine(input.loginUserId(), input.routineId());
        exerciseService.verifyExercisesExist(input.exerciseIds());

        routine.replaceWith(input.toRoutine(routine.getUserId(), routine.getClientId()));
    }
}
