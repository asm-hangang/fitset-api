package com.fitset.routine.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset._common.dto.PageQuery;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.repository.RoutineRepository;
import com.fitset.workout.domain.RoutineLastPerformed;
import com.fitset.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetRoutinesUseCase {

    private final RoutineRepository routineRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseRepository exerciseRepository;

    public record Input(
            UUID loginUserId,
            Instant updatedSince,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<RoutineOutput> items,
            boolean hasNext
    ) {

        static Output of(Slice<Routine> routines, List<RoutineLastPerformed> lastPerformed, List<Exercise> exercises) {
            Map<UUID, Instant> lastPerformedAtByRoutineId = lastPerformed.stream()
                    .collect(toMap(RoutineLastPerformed::routineId, RoutineLastPerformed::lastPerformedAt));
            Map<UUID, Exercise> exerciseById = exercises.stream().collect(toMap(Exercise::getId, identity()));

            return new Output(
                    routines.getContent().stream()
                            .map(routine -> RoutineOutput.of(
                                    routine, lastPerformedAtByRoutineId.get(routine.getId()), exerciseById))
                            .toList(),
                    routines.hasNext());
        }
    }

    public record RoutineOutput(
            UUID id,
            String name,
            boolean isAiGenerated,
            int exerciseCount,
            int setCount,
            Instant lastPerformedAt,
            Instant updatedAt,
            Instant deletedAt,
            List<ExerciseOutput> exercises
    ) {

        static RoutineOutput of(Routine routine, Instant lastPerformedAt, Map<UUID, Exercise> exerciseById) {
            return new RoutineOutput(
                    routine.getId(),
                    routine.getName(),
                    routine.isAiGenerated(),
                    routine.getExercises().size(),
                    routine.setCount(),
                    lastPerformedAt,
                    routine.getUpdatedAt(),
                    routine.getDeletedAt(),
                    routine.getExercises().stream()
                            .map(routineExercise -> ExerciseOutput.of(exerciseById.get(routineExercise.getExerciseId())))
                            .toList());
        }
    }

    public record ExerciseOutput(
            UUID exerciseId,
            String exerciseName
    ) {

        static ExerciseOutput of(Exercise exercise) {
            return new ExerciseOutput(exercise.getId(), exercise.getName());
        }
    }

    public Output execute(Input input) {
        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        Slice<Routine> routines = input.updatedSince() == null
                ? routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(
                        input.loginUserId(), pageRequest)
                : routineRepository.findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(
                        input.loginUserId(), input.updatedSince(), pageRequest);

        return Output.of(
                routines,
                workoutRepository.findLastPerformedByRoutineIdIn(
                        routines.getContent().stream().map(Routine::getId).toList()),
                exerciseRepository.findAllByIdIn(routines.getContent().stream()
                        .flatMap(routine -> routine.exerciseIds().stream())
                        .collect(toUnmodifiableSet())));
    }
}
