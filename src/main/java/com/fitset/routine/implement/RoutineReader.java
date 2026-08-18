package com.fitset.routine.implement;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.routine.domain.Routine;
import com.fitset.routine.repository.RoutineRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RoutineReader {

    private final RoutineRepository routineRepository;

    public Routine read(UUID routineId) {
        return routineRepository.findById(routineId)
                .orElseThrow(() -> new BusinessException(ErrorCode.ROUTINE_NOT_FOUND));
    }

    public List<Routine> readAllOwnedBy(UUID userId) {
        return routineRepository.findAllByUserIdOrderByUpdatedAtDesc(userId);
    }
}
