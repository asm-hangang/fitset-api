package com.fitset.workout.component;

import static java.util.stream.Collectors.groupingBy;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.page.PageQuery;
import com.fitset.common.page.PageSlice;
import com.fitset.workout.domain.WorkoutCalendarDay;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutMonth;
import com.fitset.workout.entity.WorkoutExerciseEntity;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;
import com.fitset.workout.entity.WorkoutEntity;

import com.fitset.workout.repository.WorkoutExerciseRepository;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Slice;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutFinder {

    private final WorkoutRepository workoutRepository;
    private final WorkoutExerciseRepository workoutExerciseRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;

    public Workout read(UUID workoutId) {
        return workoutRepository.findById(workoutId)
                .map(entity -> readAll(List.of(entity)).getFirst())
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
    }

    public List<WorkoutCalendarDay> findCalendarOwnedBy(UUID userId, WorkoutMonth month) {
        return workoutRepository.findCalendarByUserIdInRange(
                userId, month.startInclusive(), month.endExclusive());
    }

    public PageSlice<Workout> findPageOwnedBy(UUID userId, WorkoutMonth month, PageQuery query) {
        PageSlice<WorkoutEntity> page = PageSlice.of(fetch(userId, month, query));

        return new PageSlice<>(readAll(page.items()), page.hasNext());
    }

    private List<Workout> readAll(List<WorkoutEntity> entities) {
        if (entities.isEmpty()) {
            return List.of();
        }
        List<UUID> workoutIds = entities.stream().map(WorkoutEntity::getId).toList();
        List<WorkoutExerciseEntity> exerciseRows =
                workoutExerciseRepository.findByWorkoutIdInOrderByOrderIndexAsc(workoutIds);
        Map<UUID, List<WorkoutExerciseEntity>> exercisesByWorkoutId =
                exerciseRows.stream().collect(groupingBy(WorkoutExerciseEntity::getWorkoutId));
        Map<UUID, List<WorkoutExerciseSetEntity>> setsByWorkoutExerciseId =
                workoutExerciseSetRepository.findByWorkoutIds(workoutIds).stream()
                        .collect(groupingBy(WorkoutExerciseSetEntity::getWorkoutExerciseId));
        return entities.stream()
                .map(entity -> toWorkout(entity, exercisesByWorkoutId.getOrDefault(entity.getId(), List.of()).stream()
                        .map(exercise -> toWorkoutExercise(exercise, setsOf(setsByWorkoutExerciseId, exercise)))
                        .toList()))
                .toList();
    }

    private Workout toWorkout(WorkoutEntity entity, List<WorkoutExercise> exercises) {
        return new Workout(entity.getId(), entity.getUserId(), entity.getWorkoutTemplateId(),
                entity.getStartedAt(), entity.getEndedAt(), entity.getActiveDuration(), exercises);
    }

    private WorkoutExercise toWorkoutExercise(WorkoutExerciseEntity entity, List<WorkoutExerciseSet> sets) {
        return new WorkoutExercise(entity.getId(), entity.getExerciseId(), sets);
    }

    private List<WorkoutExerciseSet> setsOf(
            Map<UUID, List<WorkoutExerciseSetEntity>> setsByWorkoutExerciseId,
            WorkoutExerciseEntity exercise
    ) {
        return setsByWorkoutExerciseId.getOrDefault(exercise.getId(), List.of()).stream()
                .map(set -> new WorkoutExerciseSet(
                        set.getId(), set.getWeight(), set.getReps(), set.getDuration(), set.getRest()))
                .toList();
    }

    private Slice<WorkoutEntity> fetch(UUID userId, WorkoutMonth month, PageQuery query) {
        if (month == null) {
            return workoutRepository.findPageByUserId(userId, query.toPageRequest());
        }
        return workoutRepository.findPageByUserIdInRange(
                userId, month.startInclusive(), month.endExclusive(), query.toPageRequest());
    }
}
