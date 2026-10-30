package com.fitset.api.routine;

import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.util.List;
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
        List<Workout> workouts = workoutRepository.findAllByRoutineId(input.routineId());
        workouts.forEach(Workout::unlinkRoutine);
    }
}
