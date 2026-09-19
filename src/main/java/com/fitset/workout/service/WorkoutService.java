package com.fitset.workout.service;

import static java.util.stream.Collectors.toUnmodifiableSet;

import com.fitset.common.page.PageQuery;
import com.fitset.common.page.PageSlice;
import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.component.ExerciseValidator;
import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.component.ExerciseSetHistoryFinder;
import com.fitset.workout.component.PersonalRecordFinder;
import com.fitset.workout.component.WorkoutFinder;
import com.fitset.workout.component.WorkoutManager;
import com.fitset.workout.domain.CreatedWorkout;
import com.fitset.workout.domain.ExerciseSetHistory;
import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutCalendarDay;
import com.fitset.workout.domain.WorkoutMonth;
import com.fitset.workouttemplate.component.WorkoutTemplateValidator;
import java.util.List;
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
    private final ExerciseReader exerciseReader;
    private final ExerciseValidator exerciseValidator;
    private final WorkoutManager workoutManager;
    private final PersonalRecordFinder personalRecordFinder;
    private final ExerciseSetHistoryFinder exerciseSetHistoryFinder;

    public PageSlice<Workout> getWorkouts(
            UUID loginUserId,
            String yearMonth,
            int page,
            int limit
    ) {
        WorkoutMonth month = yearMonth == null ? null : new WorkoutMonth(yearMonth);

        return workoutFinder.findPageOwnedBy(loginUserId, month, PageQuery.of(page, limit));
    }

    public PageSlice<ExerciseSetHistory> getExerciseSetHistories(
            UUID loginUserId,
            UUID exerciseId,
            int page,
            int limit
    ) {
        return exerciseSetHistoryFinder.findPageOwnedBy(loginUserId, exerciseId, PageQuery.of(page, limit));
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
        List<Exercise> exercises = exerciseReader.readAllByIds(newWorkout.exerciseIds());
        List<PersonalRecord> previousRecords =
                personalRecordFinder.findAllOwnedBy(newWorkout.userId(), exercises);

        UUID workoutId = workoutManager.save(newWorkout);

        return new CreatedWorkout(workoutId,
                renewedRecords(newWorkout.userId(), exercises, previousRecords));
    }

    @Transactional
    public void updateWorkout(UUID loginUserId, UUID workoutId, NewWorkout newWorkout) {
        Workout workout = workoutFinder.read(workoutId);
        workout.verifyOwner(loginUserId);
        workoutTemplateValidator.verifyExistsIfPresent(newWorkout.workoutTemplateId());
        exerciseValidator.verifyAllExist(newWorkout.exerciseIds());

        workoutManager.update(workout.id(), newWorkout);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutFinder.read(workoutId);
        workout.verifyOwner(loginUserId);

        workoutManager.delete(workout);
    }

    private List<PersonalRecord> renewedRecords(
            UUID userId,
            List<Exercise> exercises,
            List<PersonalRecord> previousRecords
    ) {
        Set<UUID> previousSetIds = previousRecords.stream()
                .map(PersonalRecord::setId)
                .collect(toUnmodifiableSet());

        return personalRecordFinder.findAllOwnedBy(userId, exercises).stream()
                .filter(record -> !previousSetIds.contains(record.setId()))
                .toList();
    }
}
