package com.fitset.workout.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.NewWorkout.NewWorkoutExercise;
import com.fitset.workout.domain.NewWorkout.NewWorkoutSet;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.entity.WorkoutEntity;
import com.fitset.workout.entity.WorkoutExerciseEntity;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;

import com.fitset.workout.repository.WorkoutExerciseRepository;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutManager {

    private final WorkoutRepository workoutRepository;
    private final WorkoutExerciseRepository workoutExerciseRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;

    public UUID save(NewWorkout newWorkout) {
        WorkoutEntity entity = workoutRepository.save(new WorkoutEntity(
                newWorkout.userId(), newWorkout.workoutTemplateId(),
                newWorkout.startedAt(), newWorkout.endedAt(), newWorkout.activeDuration()));
        saveExercises(entity.getId(), newWorkout.exercises());

        return entity.getId();
    }

    public void update(UUID workoutId, NewWorkout newWorkout) {
        WorkoutEntity entity = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        entity.apply(newWorkout.workoutTemplateId(), newWorkout.startedAt(),
                newWorkout.endedAt(), newWorkout.activeDuration());
        deleteExercises(workoutId);
        saveExercises(workoutId, newWorkout.exercises());
    }

    public void delete(Workout workout) {
        deleteExercises(workout.id());
        workoutRepository.deleteById(workout.id());
    }

    private void saveExercises(UUID workoutId, List<NewWorkoutExercise> exercises) {
        int orderIndex = 0;
        for (NewWorkoutExercise exercise : exercises) {
            WorkoutExerciseEntity entity = workoutExerciseRepository.save(
                    new WorkoutExerciseEntity(workoutId, exercise.exerciseId(), orderIndex++));
            saveSets(entity.getId(), exercise.sets());
        }
    }

    private void saveSets(UUID workoutExerciseId, List<NewWorkoutSet> sets) {
        int orderIndex = 0;
        for (NewWorkoutSet set : sets) {
            workoutExerciseSetRepository.save(new WorkoutExerciseSetEntity(
                    workoutExerciseId, orderIndex++, set.weight(), set.reps(), set.duration(), set.rest()));
        }
    }

    private void deleteExercises(UUID workoutId) {
        workoutExerciseSetRepository.deleteByWorkoutId(workoutId);
        workoutExerciseRepository.deleteByWorkoutId(workoutId);
    }
}
