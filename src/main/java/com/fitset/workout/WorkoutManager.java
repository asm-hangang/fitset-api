package com.fitset.workout;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.workout.domain.WorkoutExercise;
import com.fitset.workout.domain.WorkoutExerciseSet;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.entity.WorkoutExerciseEntity;
import com.fitset.workout.entity.WorkoutExerciseSetEntity;
import com.fitset.workout.entity.WorkoutEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** 애그리거트를 세 테이블로 내리는 자리. 세션을 쓰는 길은 여기뿐이다. */
@Component
@RequiredArgsConstructor
public class WorkoutManager {

    private final WorkoutRepository workoutRepository;
    private final WorkoutExerciseRepository workoutExerciseRepository;
    private final WorkoutExerciseSetRepository workoutExerciseSetRepository;

    public Workout save(Workout workout) {
        WorkoutEntity entity = workout.id() == null
                ? workoutRepository.save(WorkoutEntity.of(workout))
                : replaceRoot(workout);

        return entity.toWorkout(saveExercises(entity.getId(), workout.exercises()));
    }

    public void delete(Workout workout) {
        deleteExercises(workout.id());
        workoutRepository.deleteById(workout.id());
    }

    // 세션 수정은 통째 교체라 이전 종목·세트를 지우고 다시 담는다.
    private WorkoutEntity replaceRoot(Workout workout) {
        WorkoutEntity entity = workoutRepository.findById(workout.id())
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        entity.apply(workout);
        deleteExercises(entity.getId());

        return entity;
    }

    private List<WorkoutExercise> saveExercises(UUID workoutId, List<WorkoutExercise> exercises) {
        List<WorkoutExercise> saved = new ArrayList<>();
        for (WorkoutExercise exercise : exercises) {
            WorkoutExerciseEntity entity = workoutExerciseRepository.save(
                    WorkoutExerciseEntity.of(workoutId, exercise, saved.size()));
            saved.add(entity.toWorkoutExercise(exercise.exercise(), saveSets(entity.getId(), exercise.sets())));
        }
        return saved;
    }

    private List<WorkoutExerciseSet> saveSets(UUID workoutExerciseId, List<WorkoutExerciseSet> sets) {
        List<WorkoutExerciseSet> saved = new ArrayList<>();
        for (WorkoutExerciseSet set : sets) {
            saved.add(workoutExerciseSetRepository
                    .save(WorkoutExerciseSetEntity.of(workoutExerciseId, set, saved.size()))
                    .toWorkoutExerciseSet());
        }
        return saved;
    }

    // 세트가 종목을 id 로만 가리키므로 자식부터 지운다.
    private void deleteExercises(UUID workoutId) {
        workoutExerciseSetRepository.deleteByWorkoutId(workoutId);
        workoutExerciseRepository.deleteByWorkoutId(workoutId);
    }
}
