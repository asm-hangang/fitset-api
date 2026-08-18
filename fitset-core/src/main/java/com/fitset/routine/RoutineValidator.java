package com.fitset.routine;

import com.fitset.common.BusinessException;
import com.fitset.common.ErrorCode;
import com.fitset.common.Implement;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

@Implement
@RequiredArgsConstructor
public class RoutineValidator {

    private final RoutineRepository routineRepository;

    public void verifyExistsIfPresent(UUID routineId) {
        if (routineId != null && !routineRepository.existsById(routineId)) {
            throw new BusinessException(ErrorCode.ROUTINE_NOT_FOUND);
        }
    }
}
