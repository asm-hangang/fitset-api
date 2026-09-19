package com.fitset.workout.component;

import static java.util.stream.Collectors.toMap;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.domain.ExerciseType;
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
import java.util.Collection;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class WorkoutManager {

    private final WorkoutRepository workoutRepository;
    private final WorkoutExerciseRepository workoutExerciseRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;

    public UUID save(NewWorkout newWorkout, Collection<Exercise> exercises) {
        WorkoutEntity entity = workoutRepository.save(new WorkoutEntity(
                newWorkout.userId(), newWorkout.workoutTemplateId(),
                newWorkout.startedAt(), newWorkout.endedAt(), newWorkout.activeDuration()));
        saveExercises(entity.getId(), newWorkout, exercises);

        return entity.getId();
    }

    public void update(UUID workoutId, NewWorkout newWorkout, Collection<Exercise> exercises) {
        WorkoutEntity entity = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        entity.apply(newWorkout.workoutTemplateId(), newWorkout.startedAt(),
                newWorkout.endedAt(), newWorkout.activeDuration());
        deleteExercises(workoutId);
        saveExercises(workoutId, newWorkout, exercises);
    }

    public void delete(Workout workout) {
        deleteExercises(workout.id());
        workoutRepository.deleteById(workout.id());
    }

    private void saveExercises(UUID workoutId, NewWorkout newWorkout, Collection<Exercise> exercises) {
        Map<UUID, ExerciseType> typeByExerciseId = exercises.stream()
                .collect(toMap(Exercise::id, Exercise::exerciseType));
        int orderIndex = 0;
        for (NewWorkoutExercise exercise : newWorkout.exercises()) {
            WorkoutExerciseEntity entity = workoutExerciseRepository.save(
                    new WorkoutExerciseEntity(workoutId, exercise.exerciseId(), orderIndex++));
            saveSets(entity.getId(), newWorkout.userId(),
                    typeByExerciseId.get(exercise.exerciseId()), exercise);
        }
    }

    private void saveSets(
            UUID workoutExerciseId,
            UUID userId,
            ExerciseType exerciseType,
            NewWorkoutExercise exercise
    ) {
        int orderIndex = 0;
        for (NewWorkoutSet set : exercise.sets()) {
            workoutExerciseSetRepository.save(new WorkoutExerciseSetEntity(
                    workoutExerciseId, userId, exerciseType, exercise.exerciseId(), orderIndex++,
                    set.weight(), set.reps(), set.duration(), set.rest()));
        }
    }

    private void deleteExercises(UUID workoutId) {
        workoutExerciseSetRepository.deleteByWorkoutId(workoutId);
        workoutExerciseRepository.deleteByWorkoutId(workoutId);
    }
}
