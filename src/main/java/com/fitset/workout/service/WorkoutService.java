package com.fitset.workout.service;

import static java.util.stream.Collectors.toMap;

import com.fitset.common.page.CursorSlice;
import com.fitset.common.page.PageQuery;
import com.fitset.exercise.component.ExerciseReader;
import com.fitset.exercise.domain.Exercise;
import com.fitset.workout.component.PersonalRecordFinder;
import com.fitset.workout.component.WorkoutFinder;
import com.fitset.workout.component.WorkoutManager;
import com.fitset.workout.domain.CreatedWorkout;
import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.PersonalRecord;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutCalendarDay;
import com.fitset.workout.domain.WorkoutMonth;
import com.fitset.workouttemplate.component.WorkoutTemplateValidator;
import java.math.BigDecimal;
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

    private final WorkoutFinder workoutFinder;
    private final WorkoutTemplateValidator workoutTemplateValidator;
    private final ExerciseReader exerciseReader;
    private final WorkoutManager workoutManager;
    private final PersonalRecordFinder personalRecordFinder;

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
        List<Exercise> exercises = exerciseReader.readAllByIds(newWorkout.exerciseIds());
        Map<UUID, BigDecimal> previousScores = scoresOf(newWorkout.userId(), exercises);

        UUID workoutId = workoutManager.save(newWorkout, exercises);

        return new CreatedWorkout(workoutId, renewedRecords(newWorkout.userId(), exercises, previousScores));
    }

    @Transactional
    public void updateWorkout(UUID loginUserId, UUID workoutId, NewWorkout newWorkout) {
        Workout workout = workoutFinder.read(workoutId);
        workout.verifyOwner(loginUserId);
        workoutTemplateValidator.verifyExistsIfPresent(newWorkout.workoutTemplateId());
        List<Exercise> exercises = exerciseReader.readAllByIds(newWorkout.exerciseIds());

        workoutManager.update(workout.id(), newWorkout, exercises);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutFinder.read(workoutId);
        workout.verifyOwner(loginUserId);

        workoutManager.delete(workout);
    }

    private Map<UUID, BigDecimal> scoresOf(UUID userId, List<Exercise> exercises) {
        return personalRecordFinder.findAllOwnedBy(userId, exercises).stream()
                .collect(toMap(PersonalRecord::exerciseId, PersonalRecord::score));
    }

    private List<PersonalRecord> renewedRecords(
            UUID userId,
            List<Exercise> exercises,
            Map<UUID, BigDecimal> previousScores
    ) {
        return personalRecordFinder.findAllOwnedBy(userId, exercises).stream()
                .filter(record -> beatsPrevious(record, previousScores))
                .toList();
    }

    private boolean beatsPrevious(PersonalRecord record, Map<UUID, BigDecimal> previousScores) {
        BigDecimal previousScore = previousScores.get(record.exerciseId());

        return previousScore == null || record.score().compareTo(previousScore) > 0;
    }
}
