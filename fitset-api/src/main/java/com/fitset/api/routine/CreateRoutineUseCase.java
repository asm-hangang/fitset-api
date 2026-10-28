package com.fitset.api.routine;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.routine.mapper.CreateRoutineMapper;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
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
                @NotEmpty @Valid List<@NotNull Set> sets
        ) {

            public record Set(
                    @Nullable BigDecimal defaultWeight,
                    @Nullable Integer targetReps,
                    @Nullable Integer targetDuration
            ) {
            }
        }
    }

    public record Output(
            UUID routineId
    ) {
    }

    @Transactional
    public Output execute(Input input) {
        Optional<Routine> created = routineRepository.findByUserIdAndClientId(input.loginUserId(), input.clientId());
        if (created.isPresent()) {
            created.get().verifyNotDeleted();
            return new Output(created.get().getId());
        }

        Set<UUID> exerciseIds = exerciseIdsOf(input.exercises());
        exerciseRepository.verifyAllExistByIdIn(exerciseIds);
        Routine newRoutine = CreateRoutineMapper.toRoutine(input);

        Routine routine = routineRepository.save(newRoutine);

        return new Output(routine.getId());
    }

    private Set<UUID> exerciseIdsOf(List<Input.Exercise> exercises) {
        return exercises.stream().map(Input.Exercise::exerciseId).collect(toUnmodifiableSet());
    }
}
