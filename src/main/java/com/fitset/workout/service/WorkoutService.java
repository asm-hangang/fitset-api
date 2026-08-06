package com.fitset.workout.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.routine.service.RoutineService;
import com.fitset.workout.domain.Workout;
import com.fitset.workout.domain.WorkoutSet;
import com.fitset.workout.dto.WorkoutCommitRequest;
import com.fitset.workout.dto.WorkoutDetailResponse;
import com.fitset.workout.dto.WorkoutSummaryResponse;
import com.fitset.workout.repository.WorkoutRepository;
import com.fitset.workout.repository.WorkoutRepository.WorkoutCounts;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class WorkoutService {

    private final WorkoutRepository workoutRepository;
    private final ExerciseQueryService exerciseQueryService;
    private final RoutineService routineService;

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
        verifyRoutine(loginUserId, request.routineId());
        Workout workout = Workout.create(
                loginUserId,
                request.routineId(),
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
        verifyRoutine(loginUserId, request.routineId());
        workout.replaceSnapshot(
                request.routineId(),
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

    // 아래 3개는 내부 API(AI 서버)가 쓰는 원본 조회. 집계는 하지 않고 기간·대상으로 자르기만 한다.
    public List<Workout> getRecentWorkoutEntities(UUID userId, Instant since) {
        return workoutRepository.findAllByUserIdAndStartedAtGreaterThanEqualOrderByStartedAtDesc(userId, since);
    }

    public List<Workout> getSessionEntities(UUID userId, Instant fromInclusive, Instant toExclusive, int limit) {
        return workoutRepository.findAllByUserIdAndStartedAtGreaterThanEqualAndStartedAtLessThanOrderByStartedAtDesc(
                userId, fromInclusive, toExclusive, Limit.of(limit));
    }

    public List<WorkoutCounts> getSessionCounts(Collection<UUID> workoutIds) {
        if (workoutIds.isEmpty()) {
            return List.of();
        }
        return workoutRepository.countExercisesAndSetsByWorkoutIds(workoutIds);
    }

    public List<WorkoutSet> getExerciseSetEntities(
            UUID userId, String slug, Instant fromInclusive, Instant toExclusive, int limit) {
        return workoutRepository.findSetsByUserIdAndExerciseSlug(
                userId, slug, fromInclusive, toExclusive, Limit.of(limit));
    }

    private void verifyRoutine(UUID loginUserId, UUID routineId) {
        if (routineId != null) {
            routineService.verifyOwnedRoutine(loginUserId, routineId);
        }
    }
}
