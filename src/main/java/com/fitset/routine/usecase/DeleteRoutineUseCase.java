package com.fitset.routine.usecase;

import com.fitset.routine.domain.Routine;
import com.fitset.routine.service.RoutineService;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class DeleteRoutineUseCase {

    private final RoutineService routineService;
    private final WorkoutRepository workoutRepository;

    public record Input(
            UUID loginUserId,
            UUID routineId
    ) {
    }

    public void execute(Input input) {
        Routine routine =
                routineService.getRoutine(input.loginUserId(), input.routineId());

        routine.delete();
        workoutRepository.clearRoutineId(input.routineId());
    }
}
