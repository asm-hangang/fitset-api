package com.fitset.api.routine.usecase;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.routine.usecase.mapper.GetRoutinesMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.repository.ExerciseRepository;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.workout.RoutineLastPerformed;
import com.fitset.core.domain.workout.repository.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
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
            List<Routine> items,
            boolean hasNext
    ) {

        public record Routine(
                UUID id,
                String name,
                boolean isAiGenerated,
                int exerciseCount,
                int setCount,
                Instant lastPerformedAt,
                Instant updatedAt,
                Instant deletedAt,
                List<Exercise> exercises
        ) {

            public record Exercise(
                    UUID exerciseId,
                    String exerciseName
            ) {
            }
        }
    }

    public Output execute(Input input) {
        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        Slice<Routine> routines = input.updatedSince() == null
                ? routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(
                        input.loginUserId(), pageRequest)
                : routineRepository.findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(
                        input.loginUserId(), input.updatedSince(), pageRequest);
        List<UUID> routineIds = routines.getContent().stream().map(Routine::getId).toList();
        List<RoutineLastPerformed> lastPerformed = workoutRepository.findLastPerformedByRoutineIdIn(routineIds);
        Set<UUID> exerciseIds = routines.getContent().stream()
                .flatMap(routine -> routine.exerciseIds().stream())
                .collect(toUnmodifiableSet());
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(exerciseIds);

        return GetRoutinesMapper.toOutput(routines, lastPerformed, exercises);
    }
}
