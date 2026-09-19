package com.fitset.workout;

import com.fitset.common.page.CursorSlice;
import com.fitset.common.page.PageQuery;
import com.fitset.exercise.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.domain.WorkoutCalendarDay;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutMonth;
import com.fitset.workouttemplate.WorkoutTemplateValidator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutService {

    private final WorkoutReader workoutReader;
    private final WorkoutFinder workoutFinder;
    private final ExerciseReader exerciseReader;
    private final WorkoutTemplateValidator workoutTemplateValidator;
    private final WorkoutManager workoutManager;

    public CursorSlice<Workout> getWorkouts(
            UUID loginUserId,
            String yearMonth,
            String cursor,
            int limit
    ) {
        WorkoutMonth month = yearMonth == null ? null : WorkoutMonth.of(yearMonth);

        return workoutFinder.findPageOwnedBy(loginUserId, month, PageQuery.of(cursor, limit));
    }

    public List<WorkoutCalendarDay> getWorkoutCalendar(UUID loginUserId, String yearMonth) {
        WorkoutMonth month = WorkoutMonth.of(yearMonth);

        return workoutFinder.findCalendarOwnedBy(loginUserId, month);
    }

    // 세션을 조립하려면 종목 실물이 필요하다. 없는 종목이면 여기서 EXERCISE_NOT_FOUND 로 끊긴다.
    public Map<UUID, Exercise> readExercises(List<UUID> exerciseIds) {
        return exerciseReader.readAllByIds(exerciseIds);
    }

    public Workout getWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);

        return workout;
    }

    @Transactional
    public Workout createWorkout(Workout workout) {
        workoutTemplateValidator.verifyExistsIfPresent(workout.workoutTemplateId());

        return workoutManager.save(workout);
    }

    @Transactional
    public Workout replaceWorkout(UUID loginUserId, UUID workoutId, Workout replacement) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);
        workoutTemplateValidator.verifyExistsIfPresent(replacement.workoutTemplateId());

        return workoutManager.save(workout.replaceWith(replacement));
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutReader.read(workoutId);
        workout.verifyOwner(loginUserId);

        workoutManager.delete(workout);
    }
}
