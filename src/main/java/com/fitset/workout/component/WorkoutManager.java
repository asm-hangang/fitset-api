package com.fitset.workout.component;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workout.domain.NewWorkout;
import com.fitset.workout.domain.NewWorkout.NewWorkoutExercise;
import com.fitset.workout.domain.NewWorkout.NewWorkoutSet;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.entity.WorkoutEntity;
import com.fitset.workout.entity.WorkoutExerciseEntity;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;

import com.fitset.workout.repository.WorkoutExerciseRepository;
import com.fitset.workout.repository.WorkoutExerciseSetRepository;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.ArrayList;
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

    public Workout save(NewWorkout newWorkout) {
        WorkoutEntity entity = workoutRepository.save(new WorkoutEntity(
                newWorkout.userId(), newWorkout.workoutTemplateId(),
                newWorkout.startedAt(), newWorkout.endedAt(), newWorkout.activeDuration()));

        return new Workout(entity.getId(), newWorkout.userId(), newWorkout.workoutTemplateId(),
                newWorkout.startedAt(), newWorkout.endedAt(), newWorkout.activeDuration(),
                saveExercises(entity.getId(), newWorkout.exercises()));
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

    private List<WorkoutExercise> saveExercises(UUID workoutId, List<NewWorkoutExercise> exercises) {
        List<WorkoutExercise> saved = new ArrayList<>();
        for (NewWorkoutExercise exercise : exercises) {
            WorkoutExerciseEntity entity = workoutExerciseRepository.save(
                    new WorkoutExerciseEntity(workoutId, exercise.exerciseId(), saved.size()));
            saved.add(new WorkoutExercise(entity.getId(), exercise.exerciseId(),
                    saveSets(entity.getId(), exercise.sets())));
        }
        // 최고 기록이 세트를 참조한다. 세트가 DB 에 박히기 전에 참조하면 제약에 걸린다.
        workoutExerciseSetRepository.flush();

        return saved;
    }

    private List<WorkoutExerciseSet> saveSets(UUID workoutExerciseId, List<NewWorkoutSet> sets) {
        List<WorkoutExerciseSet> saved = new ArrayList<>();
        for (NewWorkoutSet set : sets) {
            WorkoutExerciseSetEntity entity = workoutExerciseSetRepository.save(new WorkoutExerciseSetEntity(
                    workoutExerciseId, saved.size(), set.weight(), set.reps(), set.duration(), set.rest()));
            saved.add(new WorkoutExerciseSet(
                    entity.getId(), entity.getWeight(), entity.getReps(), entity.getDuration(), entity.getRest()));
        }

        return saved;
    }

    private void deleteExercises(UUID workoutId) {
        workoutExerciseSetRepository.deleteByWorkoutId(workoutId);
        workoutExerciseRepository.deleteByWorkoutId(workoutId);
    }
}
