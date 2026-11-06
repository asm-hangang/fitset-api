package com.fitset.api.dto;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.domain.training.routine.Routine;
import com.fitset.domain.training.workout.domain.Workout;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;

public record WorkoutListResponse(
        List<WorkoutResponse> items,
        boolean hasNext
) {

    public record WorkoutResponse(
            UUID id,
            @Nullable String routineName,
            Instant startedAt,
            Instant endedAt,
            int pause,
            int activeDuration,
            int exerciseCount,
            BigDecimal totalVolume,
            Instant updatedAt,
            @Nullable Instant deletedAt
    ) {
    }

    public static WorkoutListResponse of(Slice<Workout> workouts, List<Routine> routines) {
        Map<UUID, Routine> routineById = routines.stream().collect(toMap(Routine::getId, identity()));

        return new WorkoutListResponse(
                workouts.getContent().stream()
                        .map(workout -> toWorkout(workout, routineById.get(workout.getRoutineId())))
                        .toList(),
                workouts.hasNext());
    }

    private static WorkoutResponse toWorkout(Workout workout, @Nullable Routine routine) {
        return new WorkoutResponse(
                workout.getId(),
                Optional.ofNullable(routine).map(Routine::getName).orElse(null),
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
