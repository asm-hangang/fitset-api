package com.fitset.api.routine.usecase;

import com.fitset.api.routine.service.RoutineOwnershipService;
import com.fitset.api.routine.usecase.mapper.GetRoutineMapper;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.routine.Routine;
import java.math.BigDecimal;
import java.util.List;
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
            List<Exercise> exercises
    ) {

        public record Exercise(
                UUID id,
                UUID exerciseId,
                String exerciseName,
                ExerciseType exerciseType,
                int sortOrder,
                List<Set> sets
        ) {

            public record Set(
                    UUID id,
                    int sortOrder,
                    BigDecimal defaultWeight,
                    int targetReps,
                    int targetDuration
            ) {
            }
        }
    }

    public Output execute(Input input) {
        Routine routine = routineOwnershipService.getOwnedRoutine(input.loginUserId(), input.routineId());
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(routine.exerciseIds());

        return GetRoutineMapper.toOutput(routine, exercises);
    }
}
