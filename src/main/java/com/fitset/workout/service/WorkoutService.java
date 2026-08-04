package com.fitset.workout.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.WorkoutCommitRequest;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutService {

    private final WorkoutRepository workoutRepository;
    private final ExerciseQueryService exerciseQueryService;

    public List<WorkoutSummaryResponse> getWorkouts(UUID loginUserId) {
        return workoutRepository.findAllByUserIdOrderByStartedAtDesc(loginUserId).stream()
                .map(WorkoutSummaryResponse::from)
                .toList();
    }

    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        return WorkoutDetailResponse.from(workout);
    }

    @Transactional
    public WorkoutDetailResponse createWorkout(UUID loginUserId, WorkoutCommitRequest request) {
        Workout workout = Workout.create(
                loginUserId,
                request.startedAt(),
                request.endedAt(),
                request.activeDurationSeconds(),
                request.toPlans(exerciseQueryService::getExerciseEntity));
        workoutRepository.save(workout);
        return WorkoutDetailResponse.from(workout);
    }

    @Transactional
    public WorkoutDetailResponse replaceWorkout(UUID loginUserId, UUID workoutId, WorkoutCommitRequest request) {
        Workout workout = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        workout.replaceSnapshot(
                request.startedAt(),
                request.endedAt(),
                request.activeDurationSeconds(),
                request.toPlans(exerciseQueryService::getExerciseEntity));
        workoutRepository.flush();
        return WorkoutDetailResponse.from(workout);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        workoutRepository.delete(workout);
    }
}
