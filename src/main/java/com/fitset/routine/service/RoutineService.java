package com.fitset.routine.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.dto.ExerciseSummary;
import com.fitset.exercise.service.ExerciseQueryService;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.dto.RoutineCommitRequest;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.dto.RoutineSummaryResponse;
import com.fitset.routine.repository.RoutineRepository;
import java.util.List;
import java.util.Map;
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
        return toDetailResponse(routine);
    }

    public void verifyOwnedRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
    }

    @Transactional
    public RoutineDetailResponse createRoutine(UUID loginUserId, RoutineCommitRequest request) {
        // 종목 존재 확인과 응답에 실을 값 조회를 한 번에 끝낸다.
        Map<UUID, ExerciseSummary> summaries = exerciseQueryService.getExerciseSummaries(request.exerciseIds());
        Routine routine = Routine.create(
                loginUserId,
                request.name(),
                Boolean.TRUE.equals(request.isAiGenerated()),
                request.toPlans());
        routineRepository.save(routine);
        return RoutineDetailResponse.from(routine, summaries);
    }

    @Transactional
    public RoutineDetailResponse replaceRoutine(UUID loginUserId, UUID routineId, RoutineCommitRequest request) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        Map<UUID, ExerciseSummary> summaries = exerciseQueryService.getExerciseSummaries(request.exerciseIds());
        routine.replaceSnapshot(
                request.name(),
                Boolean.TRUE.equals(request.isAiGenerated()),
                request.toPlans());
        routineRepository.flush();
        return RoutineDetailResponse.from(routine, summaries);
    }

    @Transactional
    public void deleteRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        routineRepository.delete(routine);
    }

    private RoutineDetailResponse toDetailResponse(Routine routine) {
        return RoutineDetailResponse.from(routine, exerciseQueryService.getExerciseSummaries(routine.exerciseIds()));
    }
}
