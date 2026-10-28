package com.fitset.api.routine.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.routine.usecase.mapper.CreateRoutineMapper;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional
public class CreateRoutineUseCase {

    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;

    public record Input(
            UUID loginUserId,
            UUID clientId,
            String name,
            boolean aiGenerated,
            List<Exercise> exercises
    ) {

        public record Exercise(
                @NotNull UUID exerciseId,
                @NotEmpty @Valid List<Set> sets
        ) {

            public record Set(
                    BigDecimal defaultWeight,
                    Integer targetReps,
                    Integer targetDuration
            ) {
            }
        }
    }

    public record Output(
            UUID routineId
    ) {
    }

    public Output execute(Input input) {
        Optional<Routine> created = routineRepository.findByUserIdAndClientId(input.loginUserId(), input.clientId());
        if (created.isPresent()) {
            created.get().verifyNotDeleted();
            return new Output(created.get().getId());
        }
        Set<UUID> exerciseIds = input.exercises().stream().map(Input.Exercise::exerciseId).collect(toUnmodifiableSet());
        exerciseRepository.verifyAllExistByIdIn(exerciseIds);
        Routine newRoutine = CreateRoutineMapper.toRoutine(input);

        Routine routine = routineRepository.save(newRoutine);

        return new Output(routine.getId());
    }
}
