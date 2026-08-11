package com.fitset.workout.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.dto.ExerciseSummary;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.routine.repository.RoutineRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.WorkoutCommitRequest;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.fitset.workout.repository.WorkoutRepository;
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

    private final WorkoutRepository workoutRepository;
    private final ExerciseQueryService exerciseQueryService;
    private final RoutineRepository routineRepository;

    public List<WorkoutSummaryResponse> getWorkouts(UUID loginUserId) {
        return workoutRepository.findAllByUserIdOrderByStartedAtDesc(loginUserId).stream()
                .map(WorkoutSummaryResponse::from)
                .toList();
    }

    public WorkoutDetailResponse getWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        return WorkoutDetailResponse.from(workout, exerciseQueryService.getExerciseSummaries(workout.exerciseIds()));
    }

    @Transactional
    public WorkoutDetailResponse createWorkout(UUID loginUserId, WorkoutCommitRequest request) {
        verifyRoutineExists(request.routineId());
        Map<UUID, ExerciseSummary> summaries = exerciseQueryService.getExerciseSummaries(request.exerciseIds());
        Workout workout = Workout.create(
                loginUserId,
                request.routineId(),
                request.startedAt(),
                request.endedAt(),
                request.activeDurationSeconds(),
                request.toPlans());
        workoutRepository.save(workout);
        return WorkoutDetailResponse.from(workout, summaries);
    }

    @Transactional
    public WorkoutDetailResponse replaceWorkout(UUID loginUserId, UUID workoutId, WorkoutCommitRequest request) {
        Workout workout = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        verifyRoutineExists(request.routineId());
        Map<UUID, ExerciseSummary> summaries = exerciseQueryService.getExerciseSummaries(request.exerciseIds());
        workout.replaceSnapshot(
                request.routineId(),
                request.startedAt(),
                request.endedAt(),
                request.activeDurationSeconds(),
                request.toPlans());
        workoutRepository.flush();
        return WorkoutDetailResponse.from(workout, summaries);
    }

    @Transactional
    public void deleteWorkout(UUID loginUserId, UUID workoutId) {
        Workout workout = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        workoutRepository.delete(workout);
    }

    private void verifyRoutineExists(UUID routineId) {
        if (routineId != null && !routineRepository.existsById(routineId)) {
            throw new BusinessException(ErrorCode.ROUTINE_NOT_FOUND);
        }
    }
}
