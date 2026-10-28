package com.fitset.api.routine;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.api.routine.mapper.GetRoutinesMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.exercise.Exercise;
import com.fitset.core.domain.exercise.ExerciseRepository;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.workout.RoutineLastPerformed;
import com.fitset.core.domain.workout.WorkoutRepository;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetRoutinesUseCase {

    private final RoutineRepository routineRepository;
    private final WorkoutRepository workoutRepository;
    private final ExerciseRepository exerciseRepository;

    public record Input(
            UUID loginUserId,
            @Nullable Instant updatedSince,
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
                @Nullable Instant lastPerformedAt,
                Instant updatedAt,
                @Nullable Instant deletedAt,
                List<Exercise> exercises
        ) {

            public record Exercise(
                    UUID exerciseId,
                    String exerciseName
            ) {
            }
        }
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        PageRequest pageRequest = PageQuery.of(input.page(), input.limit()).toPageRequest();
        Slice<Routine> routines = findRoutines(input.loginUserId(), input.updatedSince(), pageRequest);

        List<UUID> routineIds = routineIdsOf(routines);
        List<RoutineLastPerformed> lastPerformed = workoutRepository.findLastPerformedByRoutineIdIn(routineIds);

        Set<UUID> exerciseIds = exerciseIdsOf(routines);
        List<Exercise> exercises = exerciseRepository.findAllByIdIn(exerciseIds);

        return GetRoutinesMapper.toOutput(routines, lastPerformed, exercises);
    }

    private Slice<Routine> findRoutines(UUID loginUserId, @Nullable Instant updatedSince, PageRequest pageRequest) {
        if (updatedSince == null) {
            return routineRepository.findAllByUserIdAndDeletedAtIsNullOrderByUpdatedAtDescIdDesc(loginUserId, pageRequest);
        }

        return routineRepository.findAllByUserIdAndUpdatedAtGreaterThanOrderByUpdatedAtAscIdAsc(
                loginUserId, updatedSince, pageRequest);
    }

    private List<UUID> routineIdsOf(Slice<Routine> routines) {
        return routines.getContent().stream().map(Routine::getId).toList();
    }

    private Set<UUID> exerciseIdsOf(Slice<Routine> routines) {
        return routines.getContent().stream()
                .flatMap(routine -> routine.exerciseIds().stream())
                .collect(toUnmodifiableSet());
    }
}
