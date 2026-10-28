package com.fitset.api.workout;

import com.fitset.api.workout.mapper.GetWorkoutsMapper;
import com.fitset.core.domain.common.dto.PageQuery;
import com.fitset.core.domain.routine.Routine;
import com.fitset.core.domain.routine.RoutineRepository;
import com.fitset.core.domain.workout.Workout;
import com.fitset.core.domain.workout.WorkoutMonth;
import com.fitset.core.domain.workout.WorkoutQueryDslRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
public class GetWorkoutsUseCase {

    private final WorkoutQueryDslRepository workoutQueryDslRepository;
    private final RoutineRepository routineRepository;

    public record Input(
            UUID loginUserId,
            @Nullable YearMonth yearMonth,
            @Nullable UUID routineId,
            @Nullable Instant updatedSince,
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
    }

    @Transactional(readOnly = true)
    public Output execute(Input input) {
        PageQuery pageQuery = PageQuery.of(input.page(), input.limit());
        WorkoutMonth month = monthOf(input.yearMonth());
        Slice<Workout> workouts = workoutQueryDslRepository.findPage(
                input.loginUserId(), month, input.routineId(), input.updatedSince(), pageQuery);

        List<UUID> routineIds = linkedRoutineIdsOf(workouts);
        List<Routine> routines = routineRepository.findAllByIdIn(routineIds);

        return GetWorkoutsMapper.toOutput(workouts, routines);
    }

    private @Nullable WorkoutMonth monthOf(@Nullable YearMonth yearMonth) {
        return yearMonth == null ? null : WorkoutMonth.of(yearMonth);
    }

    private List<UUID> linkedRoutineIdsOf(Slice<Workout> workouts) {
        return workouts.getContent().stream()
                .map(Workout::getRoutineId)
                .filter(Objects::nonNull)
                .toList();
    }
}
