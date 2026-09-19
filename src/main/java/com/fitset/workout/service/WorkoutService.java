package com.fitset.workout.service;

import static java.util.stream.Collectors.toMap;

import com.fitset.common.page.CursorSlice;
import com.fitset.common.page.PageQuery;
import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.component.ExerciseValidator;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
import com.fitset.workout.component.PersonalRecordManager;
import com.fitset.workout.component.WorkoutFinder;
import com.fitset.workout.component.WorkoutManager;
import com.fitset.workout.domain.CreatedWorkout;
import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutCalendarDay;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutMonth;
import com.fitset.workouttemplate.component.WorkoutTemplateValidator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutService {

    private final WorkoutFinder workoutFinder;
    private final WorkoutTemplateValidator workoutTemplateValidator;
    private final ExerciseValidator exerciseValidator;
    private final ExerciseReader exerciseReader;
    private final WorkoutManager workoutManager;
    private final PersonalRecordManager personalRecordManager;

    public CursorSlice<Workout> getWorkouts(
            UUID loginUserId,
            String yearMonth,
            String cursor,
            int limit
    ) {
        WorkoutMonth month = yearMonth == null ? null : new WorkoutMonth(yearMonth);

        return workoutFinder.findPageOwnedBy(loginUserId, month, PageQuery.of(cursor, limit));
    }

    public List<WorkoutCalendarDay> getWorkoutCalendar(UUID loginUserId, String yearMonth) {
        WorkoutMonth month = new WorkoutMonth(yearMonth);

        return workoutFinder.findCalendarOwnedBy(loginUserId, month);
    }

    public Workout getWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutFinder.read(workoutId);
        workout.verifyOwner(loginUserId);

        return workout;
    }

    @Transactional
    public CreatedWorkout createWorkout(NewWorkout newWorkout) {
        workoutTemplateValidator.verifyExistsIfPresent(newWorkout.workoutTemplateId());
        exerciseValidator.verifyAllExist(newWorkout.exerciseIds());

        Workout saved = workoutManager.save(newWorkout);

        return new CreatedWorkout(saved.id(), renewPersonalRecords(saved));
    }

    @Transactional
    public void updateWorkout(UUID loginUserId, UUID workoutId, NewWorkout newWorkout) {
        Workout workout = workoutFinder.read(workoutId);
        workout.verifyOwner(loginUserId);
        workoutTemplateValidator.verifyExistsIfPresent(newWorkout.workoutTemplateId());
        exerciseValidator.verifyAllExist(newWorkout.exerciseIds());

        Set<UUID> affectedExerciseIds = union(workout.exerciseIds(), newWorkout.exerciseIds());
        personalRecordManager.deleteAll(loginUserId, affectedExerciseIds);
        workoutManager.update(workout.id(), newWorkout);
        personalRecordManager.recalculate(loginUserId, affectedExerciseIds);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutFinder.read(workoutId);
        workout.verifyOwner(loginUserId);

        Set<UUID> affectedExerciseIds = workout.exerciseIds();
        personalRecordManager.deleteAll(loginUserId, affectedExerciseIds);
        workoutManager.delete(workout);
        personalRecordManager.recalculate(loginUserId, affectedExerciseIds);
    }

    // 최고 기록은 종목마다 따로 선다. 방금 기록한 종목을 하나씩 견줘 갈아치운 것만 모은다.
    private List<PersonalRecord> renewPersonalRecords(Workout workout) {
        Map<UUID, ExerciseType> typeByExerciseId = exerciseReader.readAllByIds(workout.exerciseIds()).stream()
                .collect(toMap(Exercise::id, Exercise::exerciseType));

        return workout.exercises().stream()
                .map(exercise -> personalRecordOf(workout, exercise, typeByExerciseId))
                .flatMap(Optional::stream)
                .toList();
    }

    private Optional<PersonalRecord> personalRecordOf(
            Workout workout,
            WorkoutExercise exercise,
            Map<UUID, ExerciseType> typeByExerciseId
    ) {
        return personalRecordManager.apply(workout, exercise, typeByExerciseId.get(exercise.exerciseId()));
    }

    // 최고 기록을 쥐고 있던 세트가 교체로 사라질 수 있어, 바뀌기 전과 후의 종목을 모두 다시 계산한다.
    private Set<UUID> union(Set<UUID> before, Set<UUID> after) {
        Set<UUID> exerciseIds = new HashSet<>(before);
        exerciseIds.addAll(after);

        return Set.copyOf(exerciseIds);
    }
}
