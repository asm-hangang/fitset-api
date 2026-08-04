package com.fitset.routine.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.common.response.ListResponse;
import com.fitset.exercise.domain.Exercise;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.domain.RoutineExercisePlan;
import com.fitset.routine.domain.RoutineSetPlan;
import com.fitset.routine.dto.RoutineCommitRequest;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.dto.RoutineSummaryResponse;
import com.fitset.routine.repository.RoutineRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoutineService {

    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;

    public ListResponse<RoutineSummaryResponse> getRoutines(UUID loginUserId) {
        return ListResponse.of(routineRepository.findAllByUserIdOrderByUpdatedAtDesc(loginUserId).stream()
                .map(RoutineSummaryResponse::from)
                .toList());
    }

    public RoutineDetailResponse getRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        return RoutineDetailResponse.from(routine);
    }

    @Transactional
    public RoutineDetailResponse createRoutine(UUID loginUserId, RoutineCommitRequest request) {
        Routine routine = Routine.create(
                loginUserId, request.name(), Boolean.TRUE.equals(request.isAiGenerated()), toPlans(request));
        routineRepository.save(routine);
        return RoutineDetailResponse.from(routine);
    }

    @Transactional
    public RoutineDetailResponse replaceRoutine(UUID loginUserId, UUID routineId, RoutineCommitRequest request) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        routine.replaceSnapshot(request.name(), Boolean.TRUE.equals(request.isAiGenerated()), toPlans(request));
        routineRepository.flush();
        return RoutineDetailResponse.from(routine);
    }

    @Transactional
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        routineRepository.delete(routine);
    }

    private List<RoutineExercisePlan> toPlans(RoutineCommitRequest request) {
        return request.exercises().stream()
                .map(exerciseRequest -> {
                    Exercise exercise = exerciseRepository.findById(exerciseRequest.exerciseId())
                            .orElseThrow(() -> new BusinessException(ErrorCode.EXERCISE_NOT_FOUND));
                    List<RoutineSetPlan> sets = exerciseRequest.sets().stream()
                            .map(setRequest -> new RoutineSetPlan(
                                    setRequest.defaultWeight(),
                                    setRequest.targetReps(),
                                    setRequest.targetDurationSeconds()))
                            .toList();
                    return new RoutineExercisePlan(exercise, sets);
                })
                .toList();
    }
}
