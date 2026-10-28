package com.fitset.api.workout.usecase.mapper;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.workout.usecase.GetWorkoutsUseCase.Output;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.workout.Workout;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Slice;

public final class GetWorkoutsMapper {

    private GetWorkoutsMapper() {
    }

    public static Output toOutput(Slice<Workout> workouts, List<Routine> routines) {
        Map<UUID, Routine> routineById = routines.stream().collect(toMap(Routine::getId, identity()));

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
