package com.fitset.workout.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset._common.dto.PageQuery;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.repository.RoutineRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.repository.WorkoutQueryDslRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class GetWorkoutsUseCase {

    private final WorkoutQueryDslRepository workoutQueryDslRepository;
    private final RoutineRepository routineRepository;

    public record Input(
            UUID loginUserId,
            YearMonth yearMonth,
            UUID routineId,
            Instant updatedSince,
            int page,
            int limit
    ) {
    }

    public record Output(
            List<WorkoutOutput> items,
            boolean hasNext
    ) {

        static Output of(Slice<Workout> workouts, List<Routine> routines) {
            Map<UUID, Routine> routineById = routines.stream().collect(toMap(Routine::getId, identity()));

            return new Output(
                    workouts.getContent().stream()
                            .map(workout -> WorkoutOutput.of(workout, routineById.get(workout.getRoutineId())))
                            .toList(),
                    workouts.hasNext());
        }
    }

    public record WorkoutOutput(
            UUID id,
            String routineName,
            Instant startedAt,
            Instant endedAt,
            int pause,
            int activeDuration,
            int exerciseCount,
            BigDecimal totalVolume,
            Instant updatedAt,
            Instant deletedAt
    ) {

        static WorkoutOutput of(Workout workout, Routine routine) {
            return new WorkoutOutput(
                    workout.getId(),
                    routine == null ? null : routine.getName(),
                    workout.getStartedAt(),
                    workout.getEndedAt(),
                    workout.pause(),
                    workout.getActiveDuration(),
                    workout.getExercises().size(),
                    workout.getTotalVolume(),
                    workout.getUpdatedAt(),
                    workout.getDeletedAt());
        }
    }

    public Output execute(Input input) {
        Slice<Workout> workouts = workoutQueryDslRepository.findPage(
                input.loginUserId(), input.yearMonth(), input.routineId(), input.updatedSince(),
                PageQuery.of(input.page(), input.limit()));

        return Output.of(
                workouts,
                routineRepository.findAllByIdIn(workouts.getContent().stream()
                        .map(Workout::getRoutineId)
                        .filter(Objects::nonNull)
                        .toList()));
    }
}
