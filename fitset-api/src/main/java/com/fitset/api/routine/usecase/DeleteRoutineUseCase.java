package com.fitset.api.routine.usecase;

import com.fitset.api.routine.service.RoutineOwnershipService;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class DeleteRoutineUseCase {

    private final RoutineOwnershipService routineOwnershipService;
    private final WorkoutRepository workoutRepository;

    public record Input(
            UUID loginUserId,
            UUID routineId
    ) {
    }

    public void execute(Input input) {
        Routine routine =
                routineOwnershipService.getOwnedRoutine(input.loginUserId(), input.routineId());

        routine.delete();
        workoutRepository.clearRoutineId(input.routineId());
    }
}
