package com.fitset.api.workout.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutQueryDslRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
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
            List<Workout> items,
            boolean hasNext
    ) {

        public record Workout(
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
        }
    }

    public Output execute(Input input) {
        Slice<Workout> workouts = workoutQueryDslRepository.findPage(
                input.loginUserId(), input.yearMonth(), input.routineId(), input.updatedSince(),
                PageQuery.of(input.page(), input.limit()));
        Map<UUID, Routine> routineById = routineRepository.findAllByIdIn(workouts.getContent().stream()
                        .map(Workout::getRoutineId)
                        .filter(Objects::nonNull)
                        .toList())
                .stream()
                .collect(toMap(Routine::getId, identity()));

        return new Output(
                workouts.getContent().stream()
                        .map(workout -> new Output.Workout(
                                workout.getId(),
                                Optional.ofNullable(routineById.get(workout.getRoutineId())).map(Routine::getName).orElse(null),
                                workout.getStartedAt(),
                                workout.getEndedAt(),
                                workout.pause(),
                                workout.getActiveDuration(),
                                workout.getExercises().size(),
                                workout.getTotalVolume(),
                                workout.getUpdatedAt(),
                                workout.getDeletedAt()))
                        .toList(),
                workouts.hasNext());
    }
}
