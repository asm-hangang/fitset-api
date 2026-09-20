package com.fitset.workout.service;

import com.fitset._common.exception.BusinessException;
import com.fitset._common.exception.ErrorCode;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.CreateWorkoutRequest;
import com.fitset.workout.repository.WorkoutRepository;
import com.fitset.workouttemplate.repository.WorkoutTemplateRepository;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional
public class WorkoutService {

    private final WorkoutRepository workoutRepository;
    private final ExerciseRepository exerciseRepository;
    private final WorkoutTemplateRepository workoutTemplateRepository;

    public UUID createWorkout(UUID loginUserId, CreateWorkoutRequest request) {
        verifyWorkoutTemplateExists(request.routineId());
        verifyExercisesExist(request.exerciseIds());

        return workoutRepository.save(request.toWorkout(loginUserId)).getId();
    }

    public void updateWorkout(UUID loginUserId, UUID workoutId, CreateWorkoutRequest request) {
        Workout workout = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        verifyWorkoutTemplateExists(request.routineId());
        verifyExercisesExist(request.exerciseIds());

        workout.replaceWith(request.toWorkout(loginUserId));
    }

    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);

        workoutRepository.delete(workout);
    }

    private void verifyExercisesExist(Set<UUID> exerciseIds) {
        if (exerciseRepository.countByIdIn(exerciseIds) != exerciseIds.size()) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }

    private void verifyWorkoutTemplateExists(UUID workoutTemplateId) {
        if (workoutTemplateId != null && !workoutTemplateRepository.existsById(workoutTemplateId)) {
            throw new BusinessException(ErrorCode.ROUTINE_NOT_FOUND);
        }
    }
}
