package com.fitset.api.routine;

import com.fitset.api.routine.mapper.GetRoutineMapper;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.exercise.ExerciseType;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetRoutineUseCase {

    private final RoutineRepository routineRepository;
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

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        Routine routine = routineRepository.getByIdAndDeletedAtIsNull(input.routineId());
        routine.verifyOwner(input.loginUserId());

        List<Exercise> exercises = exerciseRepository.findAllByIdIn(routine.exerciseIds());

        return GetRoutineMapper.toOutput(routine, exercises);
    }
}
