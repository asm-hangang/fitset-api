package com.fitset.api.workout.usecase;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;

import com.fitset.api.workout.usecase.output.WorkoutOutput;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutQueryDslRepository;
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
