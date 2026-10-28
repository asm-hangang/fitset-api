package com.fitset.api.routine.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.routine.usecase.input.ExerciseInput;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.repository.RoutineRepository;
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
        exerciseRepository.verifyAllExistByIdIn(input.exerciseIds());

        return new Output(routineRepository.save(input.toRoutine()).getId());
    }
}
