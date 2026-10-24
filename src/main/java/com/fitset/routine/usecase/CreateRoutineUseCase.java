package com.fitset.routine.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.exercise.service.ExerciseService;
import com.fitset.routine.domain.RoutineExercise;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.repository.RoutineRepository;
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
    private final ExerciseService exerciseService;

    public record Input(
            UUID loginUserId,
            UUID clientId,
            String name,
            boolean aiGenerated,
            List<ExerciseInput> exercises
    ) {

        Set<UUID> exerciseIds() {
            return exercises.stream().map(ExerciseInput::exerciseId).collect(toUnmodifiableSet());
        }

        public Routine toRoutine() {
            Routine routine = new Routine(loginUserId, clientId, name, aiGenerated);
            exercises.forEach(exercise -> exercise.addTo(routine));

            return routine;
        }
    }

    public record ExerciseInput(
            @NotNull UUID exerciseId,
            @NotEmpty @Valid List<SetInput> sets
    ) {

        private void addTo(Routine routine) {
            RoutineExercise added = routine.addExercise(exerciseId);
            sets.forEach(set -> set.addTo(added));
        }
    }

    public record SetInput(
            BigDecimal defaultWeight,
            Integer targetReps,
            Integer targetDuration
    ) {

        private void addTo(RoutineExercise exercise) {
            exercise.addSet(defaultWeight == null ? BigDecimal.ZERO : defaultWeight,
                    targetReps == null ? 0 : targetReps,
                    targetDuration == null ? 0 : targetDuration);
        }
    }

    public record Output(
            UUID routineId
    ) {
    }

    public Output execute(Input input) {
        Optional<Routine> created =
                routineRepository.findByUserIdAndClientId(input.loginUserId(), input.clientId());
        if (created.isPresent()) {
            created.get().verifyNotDeleted();
            return new Output(created.get().getId());
        }
        exerciseService.verifyExercisesExist(input.exerciseIds());

        return new Output(routineRepository.save(input.toRoutine()).getId());
    }
}
