package com.fitset.api.workout.usecase;

import com.fitset.api.workout.usecase.mapper.GetWorkoutsMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.repository.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.repository.WorkoutQueryDslRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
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
        PageQuery pageQuery = PageQuery.of(input.page(), input.limit());
        Slice<Workout> workouts = workoutQueryDslRepository.findPage(
                input.loginUserId(), input.yearMonth(), input.routineId(), input.updatedSince(),
                pageQuery);
        List<UUID> routineIds = workouts.getContent().stream()
                .map(Workout::getRoutineId)
                .filter(Objects::nonNull)
                .toList();
        List<Routine> routines = routineRepository.findAllByIdIn(routineIds);

        return GetWorkoutsMapper.toOutput(workouts, routines);
    }
}
