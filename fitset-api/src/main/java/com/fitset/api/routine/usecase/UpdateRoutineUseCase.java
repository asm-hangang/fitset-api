package com.fitset.api.routine.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.routine.service.RoutineOwnershipService;
import com.fitset.api.routine.usecase.input.ExerciseInput;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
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

    private final RoutineOwnershipService routineOwnershipService;
    private final ExerciseRepository exerciseRepository;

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
        Routine routine = routineOwnershipService.getOwnedRoutine(input.loginUserId(), input.routineId());
        exerciseRepository.verifyAllExistByIdIn(input.exerciseIds());

        routine.replaceWith(input.toRoutine(routine.getUserId(), routine.getClientId()));
    }
}
