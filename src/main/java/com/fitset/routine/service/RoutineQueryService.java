package com.fitset.routine.service;

import com.fitset.common.exception.BusinessException;
import com.fitset.common.exception.ErrorCode;
import com.fitset.common.response.ListResponse;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.dto.RoutineDetailResponse;
import com.fitset.routine.dto.RoutineSummaryResponse;
import com.fitset.routine.repository.RoutineRepository;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RoutineQueryService {

    private final RoutineRepository routineRepository;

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
}
