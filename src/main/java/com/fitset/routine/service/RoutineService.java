package com.fitset.routine.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.exercise.dto.ExerciseSummary;
import com.fitset.exercise.repository.ExerciseRepository;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.dto.RoutineCommitRequest;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.dto.RoutineSummaryResponse;
import com.fitset.routine.repository.RoutineRepository;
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
public class RoutineService {

    private final RoutineRepository routineRepository;
    private final ExerciseRepository exerciseRepository;

    public List<RoutineSummaryResponse> getRoutines(UUID loginUserId) {
        return routineRepository.findAllByUserIdOrderByUpdatedAtDesc(loginUserId).stream()
                .map(RoutineSummaryResponse::from)
                .toList();
    }

    public RoutineDetailResponse getRoutine(UUID loginUserId, UUID routineId) {
        Routine routine = routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
        routine.verifyOwner(loginUserId);
        return RoutineDetailResponse.from(routine, findExerciseSummaries(routine.exerciseIds()));
    }

    @Transactional
    public RoutineDetailResponse createRoutine(UUID loginUserId, RoutineCommitRequest request) {
        Map<UUID, ExerciseSummary> summaries = findExerciseSummaries(request.exerciseIds());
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
        Map<UUID, ExerciseSummary> summaries = findExerciseSummaries(request.exerciseIds());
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

    /** ID 하나라도 없으면 실패시켜, 존재 확인과 값 조회를 한 번에 끝낸다. */
    private Map<UUID, ExerciseSummary> findExerciseSummaries(Collection<UUID> exerciseIds) {
        Set<UUID> distinctIds = Set.copyOf(exerciseIds);
        if (distinctIds.isEmpty()) {
            return Map.of();
        }
        Map<UUID, ExerciseSummary> summaries = exerciseRepository.findSummariesByIds(distinctIds).stream()
                .collect(Collectors.toMap(ExerciseSummary::id, Function.identity()));
        if (summaries.size() != distinctIds.size()) {
            throw new BusinessException(ErrorCode.EXERCISE_NOT_FOUND);
        }
        return summaries;
    }
}
