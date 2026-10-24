package com.fitset.routine.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercise;
import com.fitset.routine.domain.RoutineSet;
import com.fitset.routine.service.RoutineService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetRoutineUseCase {

    private final RoutineService routineService;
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
            List<ExerciseOutput> exercises
    ) {

        static Output of(Routine routine, List<Exercise> exercises) {
            Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

            return new Output(
                    routine.getId(),
                    routine.getName(),
                    routine.isAiGenerated(),
                    routine.getExercises().stream()
                            .map(routineExercise -> ExerciseOutput.of(
                                    routineExercise, exerciseById.get(routineExercise.getExerciseId())))
                            .toList());
        }
    }

    public record ExerciseOutput(
            UUID id,
            UUID exerciseId,
            String exerciseName,
            ExerciseType exerciseType,
            int sortOrder,
            List<SetOutput> sets
    ) {

        static ExerciseOutput of(RoutineExercise routineExercise, Exercise exercise) {
            return new ExerciseOutput(
                    routineExercise.getId(),
                    exercise.getId(),
                    exercise.getName(),
                    exercise.getExerciseType(),
                    routineExercise.getSortOrder(),
                    routineExercise.getSets().stream().map(SetOutput::of).toList());
        }
    }

    public record SetOutput(
            UUID id,
            int sortOrder,
            BigDecimal defaultWeight,
            int targetReps,
            int targetDuration
    ) {

        static SetOutput of(RoutineSet set) {
            return new SetOutput(set.getId(), set.getSortOrder(), set.getDefaultWeight(),
                    set.getTargetReps(), set.getTargetDuration());
        }
    }

    public Output execute(Input input) {
        Routine routine = routineService.getRoutine(input.loginUserId(), input.routineId());

        return Output.of(routine, exerciseRepository.findAllByIdIn(routine.exerciseIds()));
    }
}
