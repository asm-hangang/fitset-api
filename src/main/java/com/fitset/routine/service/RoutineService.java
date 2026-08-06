package com.fitset.routine.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.routine.domain.Routine;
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
    private final ExerciseQueryService exerciseQueryService;

    public List<RoutineSummaryResponse> getRoutines(UUID loginUserId) {
        return routineRepository.findAllByUserIdOrderByUpdatedAtDesc(loginUserId).stream()
                .map(RoutineSummaryResponse::from)
                .toList();
    }

    public RoutineDetailResponse getRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        return RoutineDetailResponse.from(routine);
    }

    // 다른 도메인이 루틴 참조를 저장하기 전에 존재·소유를 확인할 때 쓰는 내부 검증.
    public void verifyOwnedRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
    }

    @Transactional
    public RoutineDetailResponse createRoutine(UUID loginUserId, RoutineCommitRequest request) {
        Routine routine = Routine.create(
                loginUserId,
                request.name(),
                Boolean.TRUE.equals(request.isAiGenerated()),
                request.toPlans(exerciseQueryService::getExerciseEntity));
        routineRepository.save(routine);
        return RoutineDetailResponse.from(routine);
    }

    @Transactional
    public RoutineDetailResponse replaceRoutine(UUID loginUserId, UUID routineId, RoutineCommitRequest request) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        routine.replaceSnapshot(
                request.name(),
                Boolean.TRUE.equals(request.isAiGenerated()),
                request.toPlans(exerciseQueryService::getExerciseEntity));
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
}
