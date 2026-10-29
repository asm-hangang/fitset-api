package com.fitset.api.routine;

import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class DeleteRoutineUseCase {

    private final RoutineRepository routineRepository;
    private final WorkoutRepository workoutRepository;

    public record Input(
            UUID loginUserId,
            UUID routineId
    ) {
    }

    @Transactional
    public void execute(Input input) {
        Routine routine = routineRepository.getByIdAndDeletedAtIsNull(input.routineId());
        routine.verifyOwner(input.loginUserId());

        routine.delete();
        workoutRepository.clearRoutineId(input.routineId(), Instant.now());
    }
}
