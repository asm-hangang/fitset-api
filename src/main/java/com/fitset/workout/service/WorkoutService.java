package com.fitset.workout.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.dto.ExerciseSummary;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.routine.repository.RoutineRepository;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.dto.WorkoutCommitRequest;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.fitset.workout.repository.WorkoutRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutService {

    private final WorkoutRepository workoutRepository;
    private final ExerciseRepository exerciseRepository;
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
        return WorkoutDetailResponse.from(workout, findExerciseSummaries(workout.exerciseIds()));
    }

    @Transactional
    public WorkoutDetailResponse createWorkout(UUID loginUserId, WorkoutCommitRequest request) {
        verifyRoutineExists(request.routineId());
        verifyAllExercisesExist(request.exerciseIds());
        Workout workout = Workout.create(
                loginUserId,
                request.routineId(),
                request.startedAt(),
                request.endedAt(),
                request.activeDurationSeconds(),
                request.toPlans());
        workoutRepository.save(workout);
        return WorkoutDetailResponse.from(workout, findExerciseSummaries(request.exerciseIds()));
    }

    @Transactional
    public WorkoutDetailResponse replaceWorkout(UUID loginUserId, UUID workoutId, WorkoutCommitRequest request) {
        Workout workout = workoutRepository.findById(workoutId)
                .orElseThrow(() -> new BusinessException(ErrorCode.WORKOUT_NOT_FOUND));
        workout.verifyOwner(loginUserId);
        verifyRoutineExists(request.routineId());
        verifyAllExercisesExist(request.exerciseIds());
        workout.replaceSnapshot(
                request.routineId(),
                request.startedAt(),
                request.endedAt(),
                request.activeDurationSeconds(),
                request.toPlans());
        workoutRepository.flush();
        return WorkoutDetailResponse.from(workout, findExerciseSummaries(request.exerciseIds()));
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

    private void verifyAllExercisesExist(Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (exerciseRepository.countByIdIn(distinctIds) != distinctIds.size()) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
    }

    // 이미 저장된 참조는 FK 가 보장하므로 존재 검증 없이 값만 채운다.
    private Map<UUID, ExerciseSummary> findExerciseSummaries(Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        return exerciseRepository.findSummariesByIds(distinctIds).stream()
                .collect(Collectors.toMap(ExerciseSummary::id, Function.identity()));
    }
}
